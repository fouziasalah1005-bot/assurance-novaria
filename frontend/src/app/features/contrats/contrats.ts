import { Component, effect, inject, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { ApiService, messageErreur } from '../../core/services/api.service';
import { AuthService } from '../../core/services/auth.service';
import { EurosPipe, JourPipe, LibellePipe } from '../../shared/pipes/format';
import { Contrat, Page } from '../../core/models/modeles';
import { Pagination } from '../../shared/components/pagination';
import { Statut } from '../../shared/components/statut';

@Component({
  selector: 'app-contrats',
  imports: [FormsModule, RouterLink, Statut, Pagination, EurosPipe, JourPipe, LibellePipe],
  template: `
    <div class="page">
      <div class="entete">
        <h1>{{ auth.gestionnaire() ? 'Contrats' : 'Mes contrats' }}</h1>
        @if (!auth.gestionnaire()) { <a class="bouton principal" routerLink="/souscription">Nouveau contrat</a> }
      </div>
      <div class="panneau pile">
        <form class="champs" (ngSubmit)="filtrer({ texte: recherche })">
          <label class="champ">Rechercher<input name="texte" type="search" [(ngModel)]="recherche" placeholder="Numéro, assuré ou objet, puis Entrée" /></label>
          <label class="champ">Statut<select name="statut" [ngModel]="statut() ?? ''" (ngModelChange)="filtrer({ statut: $event })">
            <option value="">Tous</option><option value="EN_ATTENTE_SIGNATURE">À signer</option><option value="ACTIF">Actif</option><option value="SUSPENDU">Suspendu</option><option value="RESILIE">Terminé</option></select></label>
          <label class="champ">Produit<select name="produit" [ngModel]="produit() ?? ''" (ngModelChange)="filtrer({ produit: $event })">
            <option value="">Tous</option><option value="AUTO">Auto</option><option value="HABITATION">Habitation</option></select></label>
        </form>
        @if (erreur()) { <p class="alerte" role="alert">{{ erreur() }}</p> }
        @if (resultat(); as r) {
          <div class="defilement"><table>
            <thead><tr><th>Contrat</th>@if (auth.gestionnaire()) { <th>Assuré</th> }<th>Objet assuré</th><th>Formule</th><th>Début</th><th class="droite">Prime annuelle</th><th>Statut</th></tr></thead>
            <tbody>@for (c of r.content; track c.id) {
              <tr><td><a [routerLink]="['/contrats', c.id]">{{ c.numero }}</a></td>@if (auth.gestionnaire()) { <td>{{ c.nomAssure }}</td> }
                <td>{{ c.objetAssure }}</td><td>{{ c.produit | libelle }}, {{ c.libelleFormule }}</td><td>{{ c.dateEffet | jour }}</td>
                <td class="droite nombre">{{ c.primeTtc | euros }}</td><td><app-statut [code]="c.statut" /></td></tr>
            }</tbody></table></div>
          @if (!r.content.length) { <p class="vide">Aucun contrat ne correspond à ces critères.</p> }
          <app-pagination [page]="r.page.number" [total]="r.page.totalPages" (aller)="filtrer({ page: $event })" />
        }
      </div>
    </div>
  `,
})
export class Contrats {
  private readonly api = inject(ApiService);
  private readonly router = inject(Router);
  readonly auth = inject(AuthService);
  // Filtres portés par l'URL : la recherche se partage et résiste au rechargement
  readonly texte = input<string>();
  readonly statut = input<string>();
  readonly produit = input<string>();
  readonly page = input<string>();
  readonly resultat = signal<Page<Contrat> | null>(null);
  readonly erreur = signal('');
  recherche = '';

  constructor() {
    effect(() => {
      this.recherche = this.texte() ?? '';
      const filtres = { texte: this.recherche, statut: this.statut() ?? '', produit: this.produit() ?? '', page: this.page() ?? 0 };
      this.api.lire<Page<Contrat>>('contrats', filtres).then((r) => { this.resultat.set(r); this.erreur.set(''); }, (e) => this.erreur.set(messageErreur(e)));
    });
  }

  filtrer(m: Record<string, string | number>): void {
    const propres = Object.fromEntries(Object.entries({ page: null, ...m }).map(([k, v]) => [k, v || null]));
    void this.router.navigate([], { queryParams: propres, queryParamsHandling: 'merge' });
  }
}
