import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ApiService, messageErreur } from '../../core/services/api.service';
import { EurosPipe, JourPipe, LibellePipe } from '../../shared/pipes/format';
import { Devis } from '../../core/models/modeles';
import { Statut } from '../../shared/components/statut';

@Component({
  selector: 'app-mes-devis',
  imports: [RouterLink, Statut, EurosPipe, JourPipe, LibellePipe],
  template: `
    <div class="page">
      <div class="entete"><div><h1>Mes devis</h1><p>Un devis garde son prix 30 jours. Reprenez-le quand vous voulez pour le signer.</p></div>
        <a class="bouton principal" routerLink="/souscription">Nouveau devis</a></div>
      @if (erreur()) { <p class="alerte" role="alert">{{ erreur() }}</p> }
      @if (devis(); as liste) {
        <section class="panneau" aria-label="Liste de mes devis">
          @for (d of liste; track d.id) {
            <article>
              <div><strong>{{ d.objetAssure }}</strong><small>{{ d.produit | libelle }}, {{ d.reference }}</small></div>
              <div><b class="nombre">{{ d.montantEcheance | euros }}</b><small>{{ d.fractionnement | libelle }}, {{ d.primeTtc | euros }} par an</small></div>
              <div><app-statut [code]="d.statut" />@if (d.statut !== 'TRANSFORME') { <small>{{ d.statut === 'EXPIRE' ? 'Depuis le' : "Jusqu'au" }} {{ d.expireLe | jour }}</small> }</div>
              @switch (d.statut) {
                @case ('VALIDE') { <a class="bouton principal" routerLink="/souscription" [queryParams]="{ devis: d.id }" [attr.aria-label]="'Reprendre le devis ' + d.reference">Reprendre et signer</a> }
                @case ('EXPIRE') { <a class="bouton" routerLink="/souscription" [queryParams]="{ devis: d.id }" [attr.aria-label]="'Actualiser le devis ' + d.reference">Actualiser le prix</a> }
                @default { <a class="bouton" [routerLink]="['/contrats', d.contratId]" [attr.aria-label]="'Voir le contrat issu du devis ' + d.reference">Voir le contrat</a> }
              }
            </article>
          } @empty { <p class="vide">Vous n'avez pas encore de devis. <a class="bouton principal" routerLink="/">Simuler un devis</a></p> }
        </section>
      }
    </div>
  `,
  styles: `
    article { display: grid; grid-template-columns: minmax(0, 1.6fr) minmax(0, 1.2fr) minmax(0, 1fr) 200px; gap: .8rem 1.2rem; align-items: center; padding: 1rem 0; }
    article + article { border-top: 1px solid var(--trait); }
    small { display: block; color: var(--encre-2); margin-top: .2rem; } b { font: 650 1.15rem var(--titre); }
    @media (max-width: 1150px) { article { grid-template-columns: minmax(0, 1fr) minmax(0, 1fr); } }
    @media (max-width: 560px) { article { grid-template-columns: minmax(0, 1fr); } }
  `,
})
export class MesDevis {
  readonly devis = signal<Devis[] | null>(null);
  readonly erreur = signal('');

  constructor() {
    inject(ApiService).lire<Devis[]>('devis').then((d) => this.devis.set(d), (e) => this.erreur.set(messageErreur(e)));
  }
}
