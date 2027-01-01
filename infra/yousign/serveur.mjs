/**
 * Simulateur de Yousign (API v3), sans dépendance. Il joue le rôle d'un prestataire externe :
 *   1. l'API REST appelée par contrat-service (clé d'API, mêmes chemins et mêmes champs que la vraie) ;
 *   2. la page où l'assuré signe ;
 *   3. le webhook signé en HMAC-SHA256, renvoyé en cas d'échec.
 * Aucune valeur juridique : ni certificat, ni horodatage qualifié, et le PDF n'est pas modifié.
 */
import { createServer } from 'node:http';
import { createHash, createHmac, randomInt, randomUUID, timingSafeEqual } from 'node:crypto';
import { existsSync, readFileSync, renameSync, writeFileSync } from 'node:fs';

const env = process.env;
const CLE = env.CLE_API, SECRET = env.SECRET_WEBHOOK, WEBHOOK = env.URL_WEBHOOK;
const PUBLIC = env.URL_PUBLIQUE ?? 'http://localhost:8093';
const FICHIER = env.FICHIER ?? '/donnees/demandes.json';
// Yousign attend 2 min, 6 min, 30 min, 1 h… Ici, les délais sont raccourcis pour la démonstration
const DELAIS = (env.DELAIS_REPRISE ?? '3,10,30,60,120,300,600,900').split(',').map((s) => s * 1000);
if (!CLE || !SECRET || !WEBHOOK) throw new Error('CLE_API, SECRET_WEBHOOK et URL_WEBHOOK sont obligatoires');

/** { demandes, webhooks } : les webhooks non livrés reprennent après un redémarrage. */
const etat = existsSync(FICHIER) ? JSON.parse(readFileSync(FICHIER, 'utf8')) : { demandes: {}, webhooks: {} };
const enregistrer = () => { writeFileSync(`${FICHIER}.tmp`, JSON.stringify(etat)); renameSync(`${FICHIER}.tmp`, FICHIER); };

class Erreur extends Error { constructor(statut, message) { super(message); this.statut = statut; } }
const exiger = (condition, statut, message) => { if (!condition) throw new Erreur(statut, message); };
const memes = (a, b) => { const [x, y] = [a, b].map((v) => createHash('sha256').update(String(v)).digest()); return timingSafeEqual(x, y); };
const html = (v) => String(v).replace(/[&<>"']/g, (c) => `&#${c.charCodeAt(0)};`);

// ---------- 1. API REST ----------
const vueSignataire = (s) => ({ id: s.id, info: s.info, status: s.status, signature_level: s.signature_level,
  signature_authentication_mode: s.signature_authentication_mode, signature_link: s.signature_link ?? null, redirect_urls: s.redirect_urls });
const vueDocument = (d) => ({ id: d.id, filename: d.filename, nature: d.nature, content_type: 'application/pdf', sha256: d.sha256 });
const vue = (d) => ({ id: d.id, name: d.name, status: d.status, delivery_mode: d.delivery_mode, external_id: d.external_id,
  created_at: d.created_at, completed_at: d.completed_at ?? null, expiration_date: d.expiration_date,
  documents: d.documents.map(vueDocument), signers: d.signers.map(vueSignataire) });

async function api(methode, chemin, requete, corps) {
  exiger(memes(requete.headers.authorization, `Bearer ${CLE}`), 401, 'Clé d’API absente ou incorrecte.');
  const [ressource, id, action, sousId, fin] = chemin.split('/').slice(2);
  exiger(ressource === 'signature_requests', 404, 'Chemin inconnu.');
  const json = () => { try { return JSON.parse(corps.toString() || '{}'); } catch { throw new Erreur(400, 'JSON illisible.'); } };

  if (methode === 'POST' && !id) {
    const { name, delivery_mode, external_id = null, expiration_date } = json();
    exiger(name && ['none', 'email'].includes(delivery_mode), 400, 'name et delivery_mode sont obligatoires.');
    const demande = { id: randomUUID(), name, delivery_mode, external_id, expiration_date: expiration_date ?? new Date(Date.now() + 14 * 864e5).toISOString(),
      status: 'draft', created_at: new Date().toISOString(), documents: [], signers: [] };
    etat.demandes[demande.id] = demande;
    enregistrer();
    return [201, vue(demande)];
  }
  const demande = etat.demandes[id];
  exiger(demande, 404, 'Demande inconnue.');
  if (methode === 'GET' && !action) return [200, vue(demande)];
  if (methode === 'GET' && action === 'documents' && fin === 'download') {
    const document = demande.documents.find((d) => d.id === sousId);
    exiger(document, 404, 'Document inconnu.');
    return [200, Buffer.from(document.contenu, 'base64'), 'application/pdf'];
  }
  exiger(methode === 'POST', 405, 'Méthode non autorisée.');
  exiger(demande.status === 'draft', 400, 'Cette demande est déjà activée.');

  if (action === 'documents') {
    const formulaire = await new Request('http://local/', { method: 'POST', headers: { 'content-type': requete.headers['content-type'] ?? '' }, body: corps })
      .formData().catch(() => { throw new Erreur(400, 'Formulaire multipart attendu.'); });
    const fichier = formulaire.get('file');
    exiger(fichier instanceof Blob && formulaire.get('nature') === 'signable_document', 400, 'file et nature=signable_document sont obligatoires.');
    const contenu = Buffer.from(await fichier.arrayBuffer());
    exiger(contenu.subarray(0, 5).toString() === '%PDF-', 400, 'Le document doit être un PDF.');
    const document = { id: randomUUID(), filename: fichier.name, nature: 'signable_document',
      sha256: createHash('sha256').update(contenu).digest('hex'), contenu: contenu.toString('base64') };
    demande.documents.push(document);
    enregistrer();
    return [201, vueDocument(document)];
  }
  if (action === 'signers') {
    const { info, signature_level, signature_authentication_mode, redirect_urls = {}, fields = [] } = json();
    exiger(info?.first_name && info.last_name && info.email && info.locale, 400, 'info : first_name, last_name, email et locale sont obligatoires.');
    exiger(signature_level === 'electronic_signature' && signature_authentication_mode === 'otp_email', 400, 'Le simulateur gère electronic_signature avec otp_email.');
    exiger(fields.length && fields.every((f) => demande.documents.some((d) => d.id === f.document_id)), 400, 'fields doit placer une signature sur un document de la demande.');
    const signataire = { id: randomUUID(), info, status: 'initiated', signature_level, signature_authentication_mode, redirect_urls };
    demande.signers.push(signataire);
    enregistrer();
    return [201, vueSignataire(signataire)];
  }
  if (action === 'activate') {
    exiger(demande.documents.length && demande.signers.length, 400, 'Il faut au moins un document et un signataire.');
    demande.status = 'ongoing';
    for (const s of demande.signers) {
      s.jeton = randomUUID();
      s.signature_link = `${PUBLIC}/signer/${s.jeton}`;
    }
    enregistrer();
    return [201, vue(demande)];
  }
  throw new Erreur(404, 'Chemin inconnu.');
}

// ---------- 2. Page de signature ----------
const STYLE = `*{box-sizing:border-box}body{margin:0;font:16px/1.5 system-ui,sans-serif;color:#172033;background:#f2f5fa}
.bandeau{background:#172033;color:#fff;text-align:center;padding:10px 16px;font-size:14px}main{max-width:1080px;margin:auto;padding:24px 16px;display:grid;gap:24px;grid-template-columns:minmax(0,1fr) 340px}
iframe{width:100%;height:78vh;border:1px solid #cbd4e1;border-radius:8px;background:#fff}aside{background:#fff;border:1px solid #cbd4e1;border-radius:8px;padding:20px;align-self:start}
h1{font-size:22px;line-height:1.25;margin:0 0 12px}button{font:600 16px system-ui;width:100%;min-height:46px;border-radius:8px;border:1px solid #1f4fd8;background:#1f4fd8;color:#fff;cursor:pointer;margin-top:12px}
button.second{background:#fff;color:#172033;border-color:#8592a6}input[name=code]{font:600 22px ui-monospace,monospace;letter-spacing:.3em;width:100%;padding:10px;border:1px solid #8592a6;border-radius:8px}
.mail{background:#fff6d6;border-radius:8px;padding:12px;margin:12px 0}.erreur{background:#fde8e8;color:#8f1616;border-radius:8px;padding:12px}label{display:block;margin-top:12px}
:focus-visible{outline:3px solid #f0a500;outline-offset:2px}@media(max-width:800px){main{grid-template-columns:minmax(0,1fr)}iframe{height:50vh}}`;
const page = (contenu) => `<!doctype html><html lang="fr"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Signature (simulation)</title><style>${STYLE}</style>
<div class="bandeau">Simulateur de Yousign pour la démonstration. Cette signature n’a aucune valeur juridique.</div><main>${contenu}</main></html>`;
const pageMessage = (titre, texte) => page(`<aside><h1>${html(titre)}</h1><p>${html(texte)}</p></aside>`);

function pageSignature(demande, s, erreur = '') {
  const base = `/signer/${s.jeton}`;
  const formulaire = s.code
    ? `<div class="mail"><small>E-mail simulé, envoyé à ${html(s.info.email)}</small><br>Votre code : <strong>${s.code}</strong></div>
       <form method="post" action="${base}/signer"><label>Code reçu<input name="code" inputmode="numeric" autocomplete="one-time-code" maxlength="6" required autofocus></label><button>Signer le document</button></form>`
    : `<form method="post" action="${base}/code"><label><input type="checkbox" required> J’ai lu le document et j’accepte de le signer électroniquement.</label><button>Recevoir mon code</button></form>`;
  return page(`<iframe src="${base}/document" title="Document à signer"></iframe><aside><h1>${html(demande.name)}</h1>
    <p>Signataire : <strong>${html(s.info.first_name)} ${html(s.info.last_name)}</strong></p>${erreur ? `<p class="erreur" role="alert">${html(erreur)}</p>` : ''}${formulaire}
    <form method="post" action="${base}/refuser"><button class="second">Refuser de signer</button></form></aside>`);
}

function parcours(methode, chemin, corps) {
  const [jeton, action] = chemin.split('/').slice(2);
  const demande = Object.values(etat.demandes).find((d) => d.signers.some((s) => s.jeton === jeton));
  if (!demande) return [404, pageMessage('Lien inconnu', 'Ce lien de signature n’existe pas.')];
  const s = demande.signers.find((x) => x.jeton === jeton);
  if (methode === 'GET' && action === 'document') return [200, Buffer.from(demande.documents[0].contenu, 'base64'), 'application/pdf'];
  if (demande.status === 'ongoing' && new Date(demande.expiration_date) < new Date()) terminer(demande, 'expired');
  if (demande.status !== 'ongoing') return [200, pageMessage('Demande terminée', { done: 'Ce document est déjà signé.', declined: 'Vous avez refusé de signer.', expired: 'Le délai de signature est dépassé.' }[demande.status])];
  if (methode === 'GET') return [200, pageSignature(demande, s)];

  if (action === 'code') {
    Object.assign(s, { code: String(randomInt(1e6)).padStart(6, '0'), essais: 0, status: 'notified' });
    enregistrer();
    return [303, `/signer/${jeton}`];
  }
  if (action === 'signer') {
    if (!s.code) return [303, `/signer/${jeton}`];
    if (!memes(new URLSearchParams(corps.toString()).get('code')?.trim(), s.code)) {
      s.essais++;
      const bloque = s.essais >= 3;
      if (bloque) s.code = null;
      enregistrer();
      return [422, pageSignature(demande, s, bloque ? 'Trois codes incorrects. Demandez un nouveau code.' : 'Code incorrect. Réessayez.')];
    }
    s.status = 'signed';
    terminer(demande, 'done');
    return [303, s.redirect_urls.success ?? `/signer/${jeton}`];
  }
  if (action === 'refuser') {
    s.status = 'declined';
    terminer(demande, 'declined');
    return [303, s.redirect_urls.decline ?? `/signer/${jeton}`];
  }
  return [404, pageMessage('Page inconnue', 'Cette page n’existe pas.')];
}

// ---------- 3. Webhook ----------
function terminer(demande, statut) {
  demande.status = statut;
  if (statut === 'done') demande.completed_at = new Date().toISOString();
  demande.signers.forEach((s) => { s.code = null; });
  const { documents, signers, ...reste } = vue(demande);
  const corps = JSON.stringify({ event_id: randomUUID(), event_name: `signature_request.${statut}`, event_time: String(Math.floor(Date.now() / 1000)),
    subscription_id: 'abonnement-demo', subscription_description: 'Simulateur', sandbox: true,
    data: { signature_request: { ...reste, documents: documents.map(({ id, nature }) => ({ id, nature })), signers: signers.map(({ id, status }) => ({ id, status })) } } });
  const id = randomUUID();
  etat.webhooks[id] = { corps, essai: 0 };
  enregistrer();
  void livrer(id);
}

async function livrer(id) {
  const w = etat.webhooks[id];
  let resultat;
  try {
    const reponse = await fetch(WEBHOOK, { method: 'POST', body: w.corps, redirect: 'manual', signal: AbortSignal.timeout(w.essai ? 10_000 : 1_000), headers: {
      'content-type': 'application/json', 'user-agent': 'Yousign Webhook Bot', 'x-yousign-retry': String(w.essai), 'x-yousign-issued-at': String(Math.floor(Date.now() / 1000)),
      'x-yousign-signature-256': `sha256=${createHmac('sha256', SECRET).update(w.corps).digest('hex')}` } });
    resultat = reponse.status;
  } catch (e) { resultat = e.name; }
  const livre = resultat >= 200 && resultat < 400;
  console.log(`webhook ${JSON.parse(w.corps).event_name}, essai ${w.essai} : ${resultat}`);
  const delai = DELAIS[w.essai++];
  if (livre || delai === undefined) delete etat.webhooks[id];
  else setTimeout(() => void livrer(id), delai);
  enregistrer();
}

// ---------- Serveur ----------
const serveur = createServer(async (requete, reponse) => {
  const repondre = (statut, contenu, type) => {
    const entetes = { 'cache-control': 'no-store', 'x-content-type-options': 'nosniff' };
    if (statut === 303) return reponse.writeHead(303, { ...entetes, location: contenu }).end();
    const json = !type && typeof contenu !== 'string';
    reponse.writeHead(statut, { ...entetes, 'content-type': type ?? (json ? 'application/json' : 'text/html; charset=utf-8') }).end(json ? JSON.stringify(contenu) : contenu);
  };
  try {
    const { pathname } = new URL(requete.url, 'http://local');
    const morceaux = [];
    let taille = 0;
    for await (const m of requete) { taille += m.length; exiger(taille < 10e6, 413, 'Requête trop lourde.'); morceaux.push(m); }
    const corps = Buffer.concat(morceaux);
    if (pathname === '/sante') repondre(200, { status: 'UP' });
    else if (pathname.startsWith('/v3/')) repondre(...await api(requete.method, pathname, requete, corps));
    else if (pathname.startsWith('/signer/')) repondre(...parcours(requete.method, pathname, corps));
    else repondre(404, pageMessage('Simulateur de Yousign', 'Ouvrez un lien de signature depuis un contrat à signer.'));
  } catch (e) {
    if (!e.statut) console.error(e);
    if (!reponse.headersSent) repondre(e.statut ?? 500, { type: 'about:blank', detail: e.statut ? e.message : 'Erreur interne.', status: e.statut ?? 500 });
  }
});
serveur.listen(env.PORT ?? 8080, () => {
  console.log('Simulateur de Yousign prêt');
  Object.keys(etat.webhooks).forEach((id) => void livrer(id));
});
process.on('SIGTERM', () => process.exit(0));
