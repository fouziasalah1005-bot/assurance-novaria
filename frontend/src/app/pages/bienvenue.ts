import { Component, inject, input } from '@angular/core';
import { Auth } from '../coeur/auth';

@Component({
  selector: 'app-bienvenue',
  template: `
    <div class="fond">
      <div class="cadre">
        <section>
          <p class="marque"><img src="favicon.svg" alt="" width="36" height="36" />Novaria Assurances</p>
          <h1>Assurez votre voiture ou votre logement, du devis à la signature.</h1>
          <p class="intro">Le prix s'affiche à chaque réponse, le contrat se signe en ligne et vos sinistres se suivent étape par étape.</p>
          @if (auth.indisponible()) {
            <p class="alerte" role="alert">Le service de connexion ne répond pas encore. Patientez une minute puis rechargez la page.</p>
          }
          <button class="bouton connexion" (click)="entrer(compte())">Se connecter{{ nomCompte() }}</button>
        </section>
        <section class="comptes" aria-labelledby="titre-comptes">
          <h2 id="titre-comptes">Comptes de démonstration</h2>
          <p class="petit">Mot de passe pour tous : <code>demo</code></p>
          @for (c of comptes; track c.id) {
            <button (click)="entrer(c.id)"><strong>{{ c.nom }}</strong><span>{{ c.role }}</span><small>{{ c.detail }}</small></button>
          }
          <p class="petit note">Application de démonstration : assureur, assurés et tarifs sont fictifs.</p>
        </section>
      </div>
    </div>
  `,
  styles: `
    .fond { min-height: 100dvh; background: var(--sapin-fonce); color: #fff; display: grid; place-items: center; padding: 2rem 1.25rem; }
    .cadre { max-width: 1080px; width: 100%; display: grid; grid-template-columns: 1.25fr 1fr; gap: clamp(2rem, 6vw, 5rem); align-items: center; }
    .marque { display: flex; align-items: center; gap: .7rem; font: 600 1.1rem var(--titre); margin-bottom: 2.4rem; }
    h1 { font-size: clamp(2.1rem, 1.2rem + 3.4vw, 3.5rem); line-height: 1.04; }
    .intro { margin: 1.3rem 0 2rem; font-size: 1.12rem; color: #cfe2db; max-width: 46ch; }
    .connexion { background: var(--safran); border-color: var(--safran); color: #2d2000; padding-inline: 1.8rem; min-height: 50px; }
    .connexion:hover { background: #ffd373; border-color: #ffd373; }
    .alerte { margin-bottom: 1rem; }
    .comptes { background: var(--surface); color: var(--encre); border-radius: 18px; padding: 1.6rem; display: grid; gap: .7rem; }
    .comptes button { display: grid; grid-template-columns: 1fr auto; text-align: left; gap: .1rem .8rem; padding: .85rem 1rem; border: 1px solid var(--trait); border-radius: 10px; background: #fff; cursor: pointer; }
    .comptes button:hover { border-color: var(--sapin); background: var(--sapin-pale); }
    .comptes span { font-size: .85rem; font-weight: 600; color: var(--sapin); }
    .comptes small { grid-column: 1 / -1; color: var(--encre-2); }
    code { font-family: var(--code); background: var(--fond); padding: .1rem .4rem; border-radius: 5px; }
    .note { color: var(--encre-2); }
    @media (max-width: 820px) { .cadre { grid-template-columns: 1fr; } .marque { margin-bottom: 1.4rem; } }
  `,
})
export class Bienvenue {
  readonly auth = inject(Auth);
  readonly retour = input<string>();
  /** Compte proposé après un changement de rôle depuis la page Use Case. */
  readonly compte = input<string>();
  readonly comptes = [
    { id: 'claire', nom: 'Claire Martin', role: 'Assurée', detail: 'Deux contrats à jour, un sinistre en cours' },
    { id: 'karim', nom: 'Karim Haddad', role: 'Assuré', detail: 'Jeune conducteur, une échéance impayée' },
    { id: 'sophie', nom: 'Sophie Renard', role: 'Gestionnaire', detail: 'Pilotage du portefeuille et des sinistres' },
  ];

  nomCompte(): string {
    const compte = this.comptes.find((c) => c.id === this.compte());
    return compte ? ` : ${compte.nom}` : '';
  }

  entrer(identifiant?: string): void {
    const retour = this.retour();
    // Chemin interne uniquement : pas de redirection vers un autre site
    this.auth.connecter(identifiant, retour && /^\/(?!\/)/.test(retour) ? retour : '/');
  }
}
