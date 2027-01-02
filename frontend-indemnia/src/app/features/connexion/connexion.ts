import { Component, inject, input } from '@angular/core';
import { AuthService } from '../../core/services/auth.service';

@Component({
  selector: 'app-connexion',
  template: `
    <div class="fond">
      <div class="carte pile">
        <p class="marque"><img src="favicon.svg" alt="" width="40" height="40" />Indemnia</p>
        <h1>Gestion des sinistres</h1>
        <p class="doux">Les sinistres déclarés par les assurés dans Novaria arrivent ici. Vous étudiez le dossier, vous décidez, et l'assuré reçoit la réponse dans son espace.</p>
        @if (auth.indisponible()) {
          <p class="alerte" role="alert">Le service de connexion ne répond pas encore. Patientez une minute puis rechargez la page.</p>
        } @else if (auth.connecte()) {
          <p class="alerte" role="alert">Le compte de {{ auth.nom() }} n'a pas accès à la gestion des sinistres.</p>
          <div><button class="bouton" (click)="auth.deconnecter()">Changer de compte</button></div>
        } @else {
          <button class="bouton principal" (click)="entrer()">Se connecter</button>
          <p class="petit doux">Compte de démonstration : <code>nadia</code>, mot de passe <code>demo</code></p>
        }
      </div>
    </div>
  `,
  styles: `
    .fond { min-height: 100dvh; display: grid; place-items: center; padding: 1.25rem; background: var(--marque-fonce); }
    .carte { width: min(100%, 460px); background: var(--surface); border-radius: 16px; padding: 2.2rem; gap: 1.1rem; }
    .marque { display: flex; align-items: center; gap: .7rem; font: 700 1.5rem var(--titre); color: var(--marque); }
  `,
})
export class Connexion {
  readonly auth = inject(AuthService);
  readonly retour = input<string>();

  entrer(): void {
    const retour = this.retour() ?? '/';
    // Chemin interne uniquement : pas de redirection vers un autre site
    this.auth.connecter(/^\/(?!\/)/.test(retour) ? retour : '/');
  }
}
