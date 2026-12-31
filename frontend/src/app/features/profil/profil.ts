import { Component, computed, inject } from '@angular/core';
import { AuthService } from '../../core/services/auth.service';

@Component({
  selector: 'app-profil',
  template: `
    <div class="page">
      <div class="entete"><div><h1>Mon profil</h1><p>Vos informations de connexion et de contact.</p></div></div>
      @if (message(); as m) { <p class="alerte" [class.ok]="m.reussie" [class.attention]="!m.reussie" role="status">{{ m.texte }}</p> }
      <section class="panneau pile" aria-labelledby="t-infos">
        <div class="rangee tete"><h2 id="t-infos">Informations personnelles</h2><button class="bouton principal" (click)="auth.modifierProfil()">Modifier mon profil</button></div>
        <dl class="fiche">
          <dt>Nom</dt><dd>{{ auth.nom() }}</dd>
          <dt>Adresse e-mail</dt><dd>{{ auth.email() || 'Non renseignée' }}</dd>
          @if (auth.identifiant() !== auth.email()) { <dt>Identifiant</dt><dd>{{ auth.identifiant() }}</dd> }
          <dt>Espace</dt><dd>{{ auth.gestionnaire() ? 'Gestionnaire' : 'Assuré' }}</dd>
        </dl>
        @if (!auth.gestionnaire()) { <p class="petit doux">Un changement de nom ne modifie pas les contrats déjà signés.</p> }
      </section>
      <section class="panneau pile" aria-labelledby="t-securite">
        <div class="rangee tete"><h2 id="t-securite">Sécurité</h2><button class="bouton" (click)="auth.changerMotDePasse()">Changer mon mot de passe</button></div>
        <p class="doux">Votre mot de passe est saisi uniquement sur la page de connexion sécurisée. Une nouvelle connexion peut vous être demandée.</p>
      </section>
    </div>
  `,
  styles: `.page { max-width: 820px; } .tete { justify-content: space-between; }`,
})
export class Profil {
  readonly auth = inject(AuthService);
  readonly message = computed(() => {
    const m = this.auth.modification();
    if (!m) return null;
    const sujet = m.action === 'UPDATE_PASSWORD' ? 'Votre mot de passe' : 'Votre profil';
    return { reussie: m.reussie, texte: m.reussie ? `${sujet} a été mis à jour.` : `${sujet} n'a pas été modifié.` };
  });
}
