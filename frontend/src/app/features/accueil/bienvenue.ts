import { Component, inject, input } from '@angular/core';
import { AuthService } from '../../core/services/auth.service';
import { Simulateur } from '../souscription/simulateur';

/** Page d'arrivée des visiteurs : simuler un prix sans compte, créer un compte ou se connecter. */
@Component({
  selector: 'app-bienvenue',
  imports: [Simulateur],
  template: `
    <div class="haut">
      <div class="barre">
        <p class="marque"><img src="favicon.svg" alt="" width="34" height="34" />Direct<span>&nbsp;Assurance</span></p>
        <div class="rangee">
          <button class="bouton discret" (click)="entrer(compte())">Se connecter{{ nomCompte() }}</button>
          <button class="bouton" (click)="inscrire()">Créer un compte</button>
        </div>
      </div>
      <div class="accroche">
        <div class="titre">
          <h1>Votre assurance auto ou habitation, au juste prix.</h1>
          <p>Simulez votre devis dès maintenant, sans créer de compte.</p>
          @if (auth.indisponible()) {
            <p class="alerte" role="alert">Le service de connexion ne répond pas encore. Patientez une minute puis rechargez la page.</p>
          }
        </div>
        <app-simulateur />
        <ul class="atouts">
          @for (a of atouts; track a.titre) {
            <li><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M5 12.5l4.5 4.5L19 7.5" /></svg><span><strong>{{ a.titre }}</strong>{{ a.detail }}</span></li>
          }
        </ul>
      </div>
    </div>

    <div class="corps">
      <section aria-labelledby="t-etapes">
        <h2 id="t-etapes">De la simulation au contrat</h2>
        <ol class="etapes">
          <li><strong>Simulez</strong>Le prix de chaque formule s'affiche, sans compte ni engagement.</li>
          <li><strong>Gardez votre devis</strong>Créez votre compte : le prix est garanti 30 jours.</li>
          <li><strong>Signez en ligne</strong>Un code à 6 chiffres suffit. Vous avez 14 jours pour renoncer.</li>
        </ol>
      </section>

      <section class="espace" aria-labelledby="t-espace">
        <div>
          <h2 id="t-espace">Ensuite, tout se suit dans votre espace</h2>
          <ul>
            <li>Déclarer un sinistre et suivre chaque étape du dossier</li>
            <li>Retrouver vos contrats, vos garanties et vos franchises</li>
            <li>Régler vos échéances et être prévenu en cas de retard</li>
          </ul>
        </div>
        <div class="acces">
          <button class="bouton principal" (click)="inscrire()">Créer mon compte</button>
          <button class="bouton" (click)="entrer()">J'ai déjà un compte</button>
        </div>
      </section>

      <section aria-labelledby="t-comptes">
        <h2 id="t-comptes">Essayer avec un compte de démonstration</h2>
        <p class="doux">Mot de passe pour tous : <code>demo</code></p>
        <div class="comptes">
          @for (c of comptes; track c.id) {
            <button (click)="entrer(c.id)"><strong>{{ c.nom }}</strong><span>{{ c.role }}</span><small>{{ c.detail }}</small></button>
          }
        </div>
      </section>
    </div>
    <footer>Application de démonstration, et non le site officiel de Direct Assurance : assurés, contrats et tarifs sont fictifs. N'y saisissez pas de vraies données personnelles.</footer>
  `,
  styles: `
    .haut { background: var(--sapin-fonce); color: #fff; padding: 0 max(1.25rem, calc((100vw - 1180px) / 2)) clamp(1.6rem, 3vw, 2.4rem); }
    .barre { display: flex; justify-content: space-between; align-items: center; gap: .6rem 1rem; padding: .8rem 0; } .barre .rangee { flex-wrap: nowrap; gap: .6rem; } .barre .bouton { white-space: nowrap; }
    .marque { display: flex; align-items: center; font: 700 1.25rem var(--titre); } .marque img { margin-right: .65rem; } .marque span { font-weight: 500; }
    .discret { background: none; border-color: rgb(255 255 255 / .5); color: #fff; } .discret:hover { background: rgb(255 255 255 / .12); border-color: #fff; }
    .accroche { display: grid; grid-template: 'titre carte' auto 'atouts carte' 1fr / minmax(0, 1fr) minmax(0, 430px); gap: 1.8rem clamp(2rem, 5vw, 4.5rem); padding-top: .8rem; }
    .titre { grid-area: titre; padding-top: clamp(0rem, 3vw, 2.2rem); } .atouts { grid-area: atouts; }
    app-simulateur { grid-area: carte; color: var(--encre); border-radius: var(--rayon); box-shadow: 0 18px 44px rgb(0 0 0 / .3); }
    h1 { font-size: clamp(1.8rem, 1.1rem + 2.6vw, 3.1rem); line-height: 1.08; }
    .titre p { margin-top: 1rem; font-size: 1.15rem; color: #cfe2db; max-width: 40ch; } .titre p.alerte { color: #7d2010; font-size: 1rem; }
    .atouts { list-style: none; margin: 0; padding: 0; display: grid; gap: 1.1rem; align-content: start; }
    .atouts li { display: flex; gap: .9rem; color: #cfe2db; } .atouts strong { display: block; color: #fff; font-size: 1.05rem; }
    .atouts svg { width: 26px; height: 26px; flex: none; padding: 4px; border-radius: 50%; background: var(--safran); fill: none; stroke: #2d2000; stroke-width: 3; stroke-linecap: round; stroke-linejoin: round; }

    .corps { max-width: 1220px; margin: 0 auto; padding: clamp(2.4rem, 5vw, 3.6rem) 1.25rem 4rem; display: grid; grid-template-columns: minmax(0, 1fr); gap: clamp(2.4rem, 5vw, 3.6rem); }
    .corps h2 { font-size: 1.6rem; }
    .etapes { list-style: none; counter-reset: etape; margin: 1.3rem 0 0; padding: 0; display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 1.6rem; }
    .etapes li { counter-increment: etape; border-top: 4px solid var(--sapin); padding-top: .9rem; color: var(--encre-2); }
    .etapes strong { display: block; font: 650 1.15rem var(--titre); color: var(--encre); margin-bottom: .25rem; } .etapes strong::before { content: counter(etape) '. '; }
    .espace { background: var(--sapin-pale); border-radius: 18px; padding: clamp(1.4rem, 4vw, 2.4rem); display: grid; grid-template-columns: 1fr auto; gap: 1.5rem 3rem; align-items: center; }
    .espace ul { margin: 1rem 0 0; padding-left: 1.2rem; display: grid; gap: .4rem; } .acces { display: grid; gap: .7rem; }
    .comptes { display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 270px), 1fr)); gap: .9rem; margin-top: 1rem; }
    .comptes button { display: grid; grid-template-columns: 1fr auto; text-align: left; gap: .1rem .8rem; padding: .95rem 1.1rem; border: 1px solid var(--trait); border-radius: 10px; background: var(--surface); cursor: pointer; }
    .comptes button:hover { border-color: var(--sapin); background: var(--sapin-pale); }
    .comptes span { font-size: .875rem; font-weight: 600; color: var(--sapin); } .comptes small { grid-column: 1 / -1; color: var(--encre-2); }
    code { font-family: var(--code); background: var(--surface); padding: .1rem .4rem; border-radius: 5px; }
    footer { border-top: 1px solid var(--trait); padding: 1.4rem 1.25rem 2rem; text-align: center; color: var(--encre-2); font-size: .9rem; }
    @media (max-width: 960px) { .accroche { grid-template: 'titre' 'carte' 'atouts' / minmax(0, 1fr); gap: 1.4rem; } .titre { padding-top: 0; } .titre p { margin-top: .5rem; font-size: 1.05rem; } .espace, .etapes { grid-template-columns: minmax(0, 1fr); } }
    @media (max-width: 560px) { .marque span { display: none; } .acces .bouton { width: 100%; } }
    @media (max-width: 430px) { .marque { font-size: 0; } .marque img { margin: 0; } .barre .bouton { padding-inline: .8rem; } }
  `,
})
export class Bienvenue {
  readonly auth = inject(AuthService);
  readonly retour = input<string>();
  /** Compte proposé après un changement de rôle depuis la page Use Case. */
  readonly compte = input<string>();
  readonly comptes = [
    { id: 'claire', email: 'claire.martin@example.com', nom: 'Claire Martin', role: 'Assurée', detail: 'Deux contrats à jour, un sinistre en cours' },
    { id: 'karim', email: 'karim.haddad@example.com', nom: 'Karim Haddad', role: 'Assuré', detail: 'Jeune conducteur, une échéance impayée' },
    { id: 'sophie', email: 'sophie.renard@example.com', nom: 'Sophie Renard', role: 'Gestionnaire', detail: 'Pilotage du portefeuille et des sinistres' },
  ];

  readonly atouts = [
    { titre: 'Un prix immédiat', detail: 'Comparez les formules d’un coup d’œil, avec leurs garanties et leurs franchises.' },
    { titre: 'Un devis garanti 30 jours', detail: 'Il vous attend dans votre espace, sans engagement.' },
    { titre: 'Une signature en ligne', detail: 'Et 14 jours pour changer d’avis.' },
  ];

  nomCompte(): string {
    const compte = this.comptes.find((c) => c.id === this.compte());
    return compte ? ` : ${compte.nom}` : '';
  }

  inscrire(): void {
    this.auth.inscrire(this.destination());
  }

  entrer(identifiant?: string): void {
    this.auth.connecter(this.comptes.find((c) => c.id === identifiant)?.email, this.destination());
  }

  /** Chemin interne uniquement : pas de redirection vers un autre site. */
  private destination(): string {
    const retour = this.retour();
    return retour && /^\/(?!\/)/.test(retour) ? retour : '/';
  }
}
