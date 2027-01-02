import { Component, computed, effect, inject, input, signal, untracked } from '@angular/core';
import { FormsModule, NgForm } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { ApiService, messageErreur } from '../../core/services/api.service';
import { EXEMPLES, corpsDemande, demandeVierge } from './exemples';
import { EurosPipe, JourPipe, LibellePipe, isoJour } from '../../shared/pipes/format';
import { Contrat, DemandeTarif, Devis, DevisDetail, Formule, Produit, SouscriptionCreee, Tarif } from '../../core/models/modeles';
import { NotificationService } from '../../core/services/notification.service';

@Component({
  selector: 'app-souscription',
  imports: [FormsModule, RouterLink, EurosPipe, JourPipe, LibellePipe],
  template: `
    <div class="page">
      <div class="entete"><div><h1>Nouveau contrat</h1></div></div>
      <ol class="etapes" aria-label="Étapes de la souscription">
        @for (e of etapes; track e; let i = $index) {
          <li [class.faite]="i < etape()" [attr.aria-current]="i === etape() ? 'step' : null">
            <button [disabled]="i >= etape() || etape() >= 4" (click)="etape.set(i)"><b>{{ i + 1 }}</b><span>{{ e }}</span></button>
          </li>
        }
      </ol>
      <div class="colonnes">
        <div class="panneau pile">
          @switch (etape()) {
            @case (0) {
              <h2>Que souhaitez-vous assurer ?</h2>
              <div class="choix">
                @for (p of produits; track p.code) {
                  <label [class.choisi]="demande().produit === p.code">
                    <input type="radio" name="produit" [checked]="demande().produit === p.code" (change)="choisirProduit(p.code)" />
                    <span><strong>{{ p.titre }}</strong><small>{{ p.detail }}</small></span>
                  </label>
                }
              </div>
              <div class="rangee fin"><button class="bouton principal" (click)="etape.set(1)">Continuer</button></div>
            }
            @case (1) {
              <h2>{{ demande().produit === 'AUTO' ? 'Votre véhicule et votre conduite' : 'Votre logement' }}</h2>
              <form #f="ngForm" (ngSubmit)="validerRisque(f)" class="pile" novalidate>
                @if (demande().produit === 'AUTO') {
                  @let r = demande().auto!;
                  <div class="champs">
                    <label class="champ">Véhicule<input name="vehicule" [ngModel]="r.vehicule" (ngModelChange)="auto({ vehicule: $event })" required maxlength="80" placeholder="Marque et modèle" /></label>
                    <label class="champ">Puissance fiscale (CV)<input type="number" name="puissance" [ngModel]="r.puissanceFiscale" (ngModelChange)="auto({ puissanceFiscale: $event })" required min="1" max="60" /></label>
                    <label class="champ">Valeur du véhicule (€)<input type="number" name="valeur" [ngModel]="r.valeur" (ngModelChange)="auto({ valeur: $event })" required min="500" max="150000" /></label>
                    <label class="champ">Code postal<input name="cp" [ngModel]="r.codePostal" (ngModelChange)="auto({ codePostal: $event })" required pattern="[0-9]{5}" inputmode="numeric" maxlength="5" /></label>
                    <label class="champ">Date de naissance<input type="date" name="naissance" [ngModel]="r.dateNaissance" (ngModelChange)="auto({ dateNaissance: $event })" required [max]="aujourdhui" /></label>
                    <label class="champ">Date du permis<input type="date" name="permis" [ngModel]="r.datePermis" (ngModelChange)="auto({ datePermis: $event })" required [max]="aujourdhui" /></label>
                    <label class="champ">Bonus-malus<input type="number" name="crm" [ngModel]="r.bonusMalus" (ngModelChange)="auto({ bonusMalus: $event })" required min="0.5" max="3.5" step="0.01" /><small>Entre 0,50 et 3,50, sur votre relevé d'information</small></label>
                    <label class="champ">Accidents responsables sur 3 ans<input type="number" name="sin" [ngModel]="r.sinistresResponsables" (ngModelChange)="auto({ sinistresResponsables: $event })" required min="0" max="20" /></label>
                  </div>
                  <label class="case"><input type="checkbox" name="np" [ngModel]="r.resiliePourNonPaiement" (ngModelChange)="auto({ resiliePourNonPaiement: $event })" />Un assureur a résilié mon contrat pour non-paiement dans les 24 derniers mois</label>
                } @else {
                  @let h = demande().habitation!;
                  <div class="champs">
                    <label class="champ">Type de logement<select name="type" [ngModel]="h.typeLogement" (ngModelChange)="habitation({ typeLogement: $event })"><option value="APPARTEMENT">Appartement</option><option value="MAISON">Maison</option></select></label>
                    <label class="champ">Vous êtes<select name="occupation" [ngModel]="h.occupation" (ngModelChange)="habitation({ occupation: $event })"><option value="LOCATAIRE">Locataire</option><option value="PROPRIETAIRE">Propriétaire occupant</option></select></label>
                    <label class="champ">Surface (m²)<input type="number" name="surface" [ngModel]="h.surface" (ngModelChange)="habitation({ surface: $event })" required min="9" max="1000" /></label>
                    <label class="champ">Code postal<input name="cp" [ngModel]="h.codePostal" (ngModelChange)="habitation({ codePostal: $event })" required pattern="[0-9]{5}" inputmode="numeric" maxlength="5" /></label>
                    <label class="champ">Valeur de vos biens (€)<input type="number" name="capital" [ngModel]="h.capitalMobilier" (ngModelChange)="habitation({ capitalMobilier: $event })" required min="1000" max="200000" /><small>Meubles, appareils, vêtements</small></label>
                    <label class="champ">Sinistres sur 3 ans<input type="number" name="sin" [ngModel]="h.sinistres" (ngModelChange)="habitation({ sinistres: $event })" required min="0" max="20" /></label>
                  </div>
                  <label class="case"><input type="checkbox" name="alarme" [ngModel]="h.alarme" (ngModelChange)="habitation({ alarme: $event })" />Le logement est équipé d'une alarme</label>
                  <label class="case"><input type="checkbox" name="np" [ngModel]="h.resiliePourNonPaiement" (ngModelChange)="habitation({ resiliePourNonPaiement: $event })" />Un assureur a résilié mon contrat pour non-paiement dans les 24 derniers mois</label>
                }
                @if (saisieInvalide()) { <p class="alerte" role="alert">Complétez ou corrigez les champs signalés en rouge.</p> }
                <div class="rangee fin"><button type="button" class="bouton" (click)="etape.set(0)">Retour</button><button class="bouton principal">Voir les formules</button></div>
              </form>
            }
            @case (2) {
              <h2>Choisissez votre formule</h2>
              <div class="choix formules">
                @for (f of formulesProduit(); track f.code) {
                  <label [class.choisi]="demande().formule === f.code">
                    <input type="radio" name="formule" [checked]="demande().formule === f.code" (change)="modifier({ formule: f.code })" />
                    <span><strong>{{ f.libelle }}</strong><small>Franchise {{ f.franchise | euros }}</small>
                      <span class="garanties">@for (g of f.garanties; track g) { <i>{{ g | libelle }}</i> }</span></span>
                  </label>
                }
              </div>
              <label class="champ">Rythme de paiement
                <select [ngModel]="demande().fractionnement" (ngModelChange)="modifier({ fractionnement: $event })">
                  <option value="ANNUEL">Annuel, sans frais</option><option value="SEMESTRIEL">Semestriel (+2 %)</option>
                  <option value="TRIMESTRIEL">Trimestriel (+3 %)</option><option value="MENSUEL">Mensuel (+5 %)</option>
                </select></label>
              <div class="rangee fin"><button class="bouton" (click)="etape.set(1)">Retour</button>
                <button class="bouton principal" [disabled]="!tarif() || occupe()" (click)="enregistrerDevis()">Enregistrer ce devis</button></div>
            }
            @case (3) {
              @if (devis(); as d) {
                <h2>Vérifiez avant de signer</h2>
                <p class="alerte ok">Devis {{ d.reference }} enregistré, prix garanti jusqu'au {{ d.expireLe | jour }}.</p>
                <dl class="fiche">
                  <dt>Objet assuré</dt><dd>{{ d.objetAssure }}</dd>
                  <dt>Formule</dt><dd>{{ formuleChoisie()?.libelle }}</dd>
                  <dt>Garanties</dt><dd>@for (g of formuleChoisie()?.garanties ?? []; track g; let fin = $last) { {{ g | libelle }}{{ fin ? '' : ',' }} }</dd>
                  <dt>Franchise</dt><dd>{{ formuleChoisie()?.franchise | euros }}</dd>
                  <dt>Prime annuelle</dt><dd>{{ d.primeTtc | euros }}</dd>
                  <dt>Paiement</dt><dd>{{ d.montantEcheance | euros }}, {{ (demande().fractionnement | libelle).toLowerCase() }}</dd>
                </dl>
                <div class="champs">
                  <label class="champ">Début du contrat<input type="date" [(ngModel)]="dateEffet" [min]="aujourdhui" [max]="dateMax" /></label>
                  <label class="champ">IBAN de prélèvement<input [(ngModel)]="iban" maxlength="42" autocomplete="off" placeholder="FR76…" />
                    <small>Démonstration : <button type="button" class="lien" (click)="iban = 'FR76 3000 6000 0112 3456 7890 189'">utiliser un IBAN d'exemple</button></small></label>
                </div>
                <label class="case"><input type="checkbox" [(ngModel)]="accepte" />J'ai lu les conditions générales et la fiche d'information, et je les accepte. Je dispose de 14 jours pour renoncer.</label>
                <div class="rangee fin"><button class="bouton" (click)="etape.set(2)">Retour</button>
                  <button class="bouton principal" [disabled]="occupe() || !accepte || !iban.trim() || !dateEffet" (click)="souscrire()">Continuer vers la signature</button></div>
              }
            }
            @case (4) {
              @if (contrat()?.signatureYousign) {
                <h2>Signez votre contrat</h2>
                <p>Le contrat {{ contrat()?.numero }} est prêt. Vous allez le lire et le signer chez Yousign, notre partenaire de signature électronique (simulé), puis vous reviendrez ici.</p>
                <div class="rangee"><button class="bouton principal" [disabled]="occupe()" (click)="signerAvecYousign()">Signer avec Yousign</button><a class="bouton" [routerLink]="['/contrats', contrat()?.id]">Signer plus tard</a></div>
              } @else {
              <h2>Signez avec votre code</h2>
              <p>Nous avons envoyé un code à 6 chiffres. Il est valable 10 minutes et 3 essais.</p>
              @if (codeRecu(); as c) {
                <div class="sms"><small>SMS simulé</small><strong>{{ c.titre }}</strong><span>{{ c.message }}</span></div>
              } @else { <p class="doux">Envoi du code en cours…</p> }
              <form class="rangee" (ngSubmit)="signer()">
                <label class="champ">Code reçu<input class="code" name="code" [(ngModel)]="code" inputmode="numeric" autocomplete="one-time-code" maxlength="6" /></label>
                <button class="bouton principal bas" [disabled]="occupe() || code.length !== 6">Signer le contrat</button>
                <button type="button" class="bouton bas" [disabled]="occupe()" (click)="renvoyer()">Renvoyer un code</button>
              </form>
              }
            }
            @case (5) {
              @if (contrat(); as c) {
                <h2>Votre contrat est signé</h2>
                <p>Le contrat <strong>{{ c.numero }}</strong> vous couvre à partir du {{ c.dateEffet | jour }}. Vous pouvez y renoncer jusqu'au {{ c.finRenonciation | jour }}.</p>
                <p class="petit doux">Empreinte de la signature : <span class="empreinte">{{ c.empreinteSignature }}</span></p>
                <div class="rangee"><a class="bouton principal" [routerLink]="['/contrats', c.id]">Voir mon contrat</a><a class="bouton" routerLink="/">Retour à l'accueil</a></div>
              }
            }
          }
          @if (erreur()) { <p class="alerte" role="alert">{{ erreur() }}</p> }
        </div>
        @if (etape() < 4) {
          <aside class="prix" aria-label="Votre prix" aria-live="polite">
            @if (tarif(); as t) {
              <span>Votre prix</span>
              <strong class="nombre">{{ t.montantEcheance | euros }}</strong>
              <span>{{ periodicite() }}, soit {{ t.primeTtc | euros }} par an</span>
              <h3>Ce qui compose ce prix</h3>
              <ul>@for (l of t.detail; track l.libelle) { <li><span>{{ l.libelle }}</span><b class="nombre">{{ $first ? '' : l.impact > 0 ? '+' : '' }}{{ l.impact | euros }}</b></li> }
                <li><span>Taxes</span><b class="nombre">+{{ t.taxes | euros }}</b></li></ul>
            } @else if (etape() === 3 && devis(); as d) {
              <span>Votre prix garanti</span>
              <strong class="nombre">{{ d.montantEcheance | euros }}</strong>
              <span>{{ periodicite() }}, soit {{ d.primeTtc | euros }} par an</span>
            } @else if (refus()) {
              <span>Souscription impossible en ligne</span><p>{{ refus() }}</p>
            } @else { <span>Votre prix</span><p>Il s'affichera dès que votre dossier sera complet.</p> }
          </aside>
        }
      </div>
    </div>
  `,
  styles: `
    .etapes { list-style: none; display: flex; gap: .4rem; padding: 0; margin: 0; overflow-x: auto; }
    .etapes li { flex: 1; min-width: 44px; border-top: 4px solid var(--trait); }
    .etapes li.faite, .etapes li[aria-current] { border-color: var(--sapin); }
    .etapes button { background: none; border: 0; padding: .6rem 0; display: flex; gap: .5rem; align-items: baseline; font-size: .92rem; color: var(--encre-2); cursor: pointer; min-height: 44px; }
    .etapes button:disabled { cursor: default; }
    .etapes li[aria-current] button { color: var(--encre); font-weight: 650; }
    .colonnes { display: grid; grid-template-columns: minmax(0, 1fr) 320px; gap: 1.4rem; align-items: start; }
    .choix { display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 230px), 1fr)); gap: .8rem; }
    .choix.formules { grid-template-columns: 1fr; }
    .choix label { display: flex; gap: .8rem; padding: 1.1rem; border: 1px solid var(--trait); border-radius: 10px; cursor: pointer; }
    .choix label:hover { border-color: var(--sapin); }
    .choix label.choisi { border-color: var(--sapin); background: var(--sapin-pale); box-shadow: inset 0 0 0 1px var(--sapin); }
    .choix strong { font: 650 1.1rem var(--titre); display: block; }
    .choix small { color: var(--encre-2); }
    .garanties { display: flex; flex-wrap: wrap; gap: .15rem .9rem; margin-top: .4rem; font-size: .89rem; }
    .garanties i { font-style: normal; }
    .garanties i::before { content: '✓ '; color: var(--sapin); font-weight: 700; }
    .fin { justify-content: flex-end; margin-top: .4rem; }
    form.envoye input.ng-invalid, .ng-submitted input.ng-invalid { border-color: var(--rouge); box-shadow: 0 0 0 1px var(--rouge); }
    .prix { background: var(--sapin-fonce); color: #fff; border-radius: var(--rayon); padding: 1.4rem; display: grid; gap: .3rem; position: sticky; top: 5.2rem; }
    .prix > span { color: #cfe2db; font-size: .93rem; }
    .prix strong { font: 700 2.4rem/1.1 var(--titre); color: var(--safran); }
    .prix h3 { margin-top: 1rem; font-size: .95rem; }
    .prix ul { list-style: none; padding: 0; margin: 0; font-size: .89rem; }
    .prix li { display: flex; justify-content: space-between; gap: 1rem; padding: .35rem 0; border-top: 1px solid rgb(255 255 255 / .16); }
    .prix b { font-weight: 550; white-space: nowrap; }
    .sms { background: var(--safran-pale); border-radius: 14px 14px 14px 3px; padding: .9rem 1.1rem; display: grid; max-width: 400px; }
    .sms small { color: var(--safran-encre); }
    .code { font: 600 1.4rem var(--code) !important; letter-spacing: .3em; max-width: 210px; }
    .bas { align-self: flex-end; }
    .lien { background: none; border: 0; padding: 0; color: var(--sapin); text-decoration: underline; cursor: pointer; }
    .empreinte { font-family: var(--code); overflow-wrap: anywhere; }
    @media (max-width: 1100px) { .colonnes { grid-template-columns: 1fr; } .prix { position: static; order: -1; } .etapes li:not([aria-current]) span { display: none; } }
  `,
})
export class Souscription {
  private readonly api = inject(ApiService);
  private readonly notifications = inject(NotificationService);
  private readonly routeur = inject(Router);
  readonly exemple = input<string>();
  /** Devis enregistré à reprendre : /souscription?devis=… */
  readonly devisRepris = input<string | undefined>(undefined, { alias: 'devis' });

  readonly etapes = ['Produit', 'Votre situation', 'Formule', 'Récapitulatif', 'Signature'];
  readonly produits = [
    { code: 'AUTO' as Produit, titre: 'Une voiture', detail: 'Au tiers, tiers étendu ou tous risques' },
    { code: 'HABITATION' as Produit, titre: 'Un logement', detail: 'Locataire ou propriétaire occupant' },
  ];
  readonly aujourdhui = isoJour();
  readonly dateMax = isoJour(60);

  readonly etape = signal(0);
  readonly demande = signal<DemandeTarif>(demandeVierge());
  readonly tarif = signal<Tarif | null>(null);
  readonly refus = signal('');
  readonly erreur = signal('');
  readonly occupe = signal(false);
  readonly saisieInvalide = signal(false);
  readonly devis = signal<Devis | null>(null);
  readonly contrat = signal<Contrat | null>(null);
  private readonly formules = signal<Formule[]>([]);

  readonly formulesProduit = computed(() => this.formules().filter((f) => f.produit === this.demande().produit));
  readonly formuleChoisie = computed(() => this.formules().find((f) => f.code === this.demande().formule));
  readonly periodicite = computed(() => ({ ANNUEL: 'par an', SEMESTRIEL: 'par semestre', TRIMESTRIEL: 'par trimestre', MENSUEL: 'par mois' })[this.demande().fractionnement]);
  readonly codeRecu = computed(() => {
    const id = this.contrat()?.id;
    return id && this.notifications.liste().find((n) => n.lien === `/contrats/${id}` && n.titre.startsWith('Code de signature'));
  });

  dateEffet = isoJour(1);
  iban = '';
  accepte = false;
  code = '';
  private minuterie?: ReturnType<typeof setTimeout>;
  private derniereDemande = 0;
  private contratCree?: string;

  constructor() {
    this.api.lire<Formule[]>('souscriptions/formules').then((f) => this.formules.set(f), (e) => this.erreur.set(messageErreur(e)));
    effect(() => {
      const modele = EXEMPLES[this.exemple() ?? ''];
      if (modele) {
        untracked(() => {
          this.demande.set({ ...demandeVierge(), ...modele });
          this.etape.set(1);
        });
      }
    });
    effect(() => {
      const id = this.devisRepris();
      if (id) untracked(() => void this.reprendre(id));
    });
    // Prix en direct : recalcul 350 ms après la dernière saisie
    effect(() => {
      const demande = this.demande();
      this.etape();
      clearTimeout(this.minuterie);
      this.minuterie = setTimeout(() => void this.calculer(demande), 350);
    });
    effect(() => {
      this.etape();
      untracked(() => this.erreur.set(''));
    });
  }

  choisirProduit(produit: Produit): void {
    this.modifier({ produit, formule: produit === 'AUTO' ? 'TIERS_PLUS' : 'CONFORT' });
  }
  modifier(m: Partial<DemandeTarif>): void {
    this.demande.update((d) => ({ ...d, ...m }));
  }
  auto(m: Partial<DemandeTarif['auto']>): void {
    this.demande.update((d) => ({ ...d, auto: { ...d.auto!, ...m } }));
  }
  habitation(m: Partial<DemandeTarif['habitation']>): void {
    this.demande.update((d) => ({ ...d, habitation: { ...d.habitation!, ...m } }));
  }

  /** Devis valable : directement au récapitulatif. Devis expiré : retour aux formules pour un prix à jour. */
  private reprendre(id: string): Promise<void> {
    return this.executer(async () => {
      const { devis, demande } = await this.api.lire<DevisDetail>(`devis/${id}`);
      if (devis.statut === 'TRANSFORME') {
        await this.routeur.navigate(['/devis']);
        return;
      }
      const vierge = demandeVierge();
      this.demande.set({ ...demande, auto: demande.auto ?? vierge.auto, habitation: demande.habitation ?? vierge.habitation });
      if (devis.statut === 'VALIDE') this.devis.set(devis);
      this.etape.set(devis.statut === 'VALIDE' ? 3 : 2);
    });
  }

  validerRisque(f: NgForm): void {
    this.saisieInvalide.set(!!f.invalid);
    if (f.invalid) return;
    if (this.refus()) {
      this.erreur.set(this.refus());
    } else {
      this.etape.set(2);
    }
  }

  enregistrerDevis(): Promise<void> {
    return this.executer(async () => {
      this.devis.set(await this.api.envoyer<Devis>('devis', corpsDemande(this.demande())));
      this.contratCree = undefined;
      this.etape.set(3);
    });
  }

  souscrire(): Promise<void> {
    return this.executer(async () => {
      // Le contrat est créé dans la réponse. S'il ne s'affiche pas, un nouvel essai le relit sans souscrire deux fois
      this.contratCree ??= (await this.api.envoyer<SouscriptionCreee>('souscriptions', {
        devisId: this.devis()!.id, dateEffet: this.dateEffet, iban: this.iban, conditionsAcceptees: this.accepte,
      })).contratId;
      this.contrat.set(await this.api.lire<Contrat>(`contrats/${this.contratCree}`));
      this.etape.set(4);
      if (!this.contrat()!.signatureYousign) this.attendreCode();
    });
  }

  signerAvecYousign(): Promise<void> {
    return this.executer(async () => {
      location.assign((await this.api.envoyer<{ lien: string }>(`contrats/${this.contrat()!.id}/demandes-signature`)).lien);
    });
  }

  renvoyer(): Promise<void> {
    return this.executer(async () => {
      await this.api.envoyer(`contrats/${this.contrat()!.id}/codes-signature`);
      this.attendreCode();
    });
  }

  signer(): Promise<void> {
    return this.executer(async () => {
      this.contrat.set(await this.api.envoyer<Contrat>(`contrats/${this.contrat()!.id}/signatures`, { code: this.code }));
      this.etape.set(5);
    });
  }

  /** Le code arrive par Kafka : quelques lectures rapprochées évitent d'attendre le rafraîchissement périodique. */
  private attendreCode(): void {
    [800, 1600, 3000].forEach((delai) => setTimeout(() => void this.notifications.rafraichir(), delai));
  }

  private async calculer(demande: DemandeTarif): Promise<void> {
    if (this.etape() === 0 || this.etape() > 2) return;
    const numero = ++this.derniereDemande;
    let tarif: Tarif | null = null;
    let refus = '';
    try {
      tarif = await this.api.envoyer<Tarif>('souscriptions/tarifications', corpsDemande(demande));
    } catch (e) {
      // 400 : saisie encore incomplète. 422 : refus de souscription à expliquer.
      const statut = (e as { status?: number }).status;
      if (statut !== 400) refus = messageErreur(e);
    }
    // Une réponse lente ne doit pas écraser un calcul plus récent
    if (numero === this.derniereDemande) {
      this.tarif.set(tarif);
      this.refus.set(refus);
    }
  }

  private async executer(action: () => Promise<void>): Promise<void> {
    this.occupe.set(true);
    this.erreur.set('');
    try {
      await action();
    } catch (e) {
      this.erreur.set(messageErreur(e));
    } finally {
      this.occupe.set(false);
    }
  }
}
