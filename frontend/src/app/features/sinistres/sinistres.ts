import { Component, effect, inject, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { ApiService, messageErreur } from '../../core/services/api.service';
import { AuthService } from '../../core/services/auth.service';
import { EurosPipe, JourPipe } from '../../shared/pipes/format';
import { Page, Sinistre } from '../../core/models/modeles';
import { Pagination } from '../../shared/components/pagination';
import { Statut } from '../../shared/components/statut';

@Component({
  selector: 'app-sinistres',
  imports: [FormsModule, RouterLink, Statut, Pagination, EurosPipe, JourPipe],
  template: `
    <div class="page">
      <div class="entete"><h1>{{ auth.gestionnaire() ? 'Sinistres' : 'Mes sinistres' }}</h1>
        @if (!auth.gestionnaire()) { <a class="bouton principal" routerLink="/sinistres/declarer">Déclarer un sinistre</a> }</div>
      <div class="panneau pile">
        <form class="champs" (ngSubmit)="filtrer({ texte: recherche })">
          <label class="champ">Rechercher<input name="texte" type="search" [(ngModel)]="recherche" placeholder="Dossier, contrat ou assuré, puis Entrée" /></label>
          <label class="champ">Statut<select name="statut" [ngModel]="statut() ?? ''" (ngModelChange)="filtrer({ statut: $event })">
            <option value="">Tous</option><option value="DECLARE">Déclaré</option><option value="EN_INSTRUCTION">En cours d'étude</option><option value="EXPERTISE">En expertise</option><option value="ACCEPTE">Accepté</option><option value="REFUSE">Refusé</option><option value="INDEMNISE">Indemnisé</option></select></label>
        </form>
        @if (erreur()) { <p class="alerte" role="alert">{{ erreur() }}</p> }
        @if (resultat(); as r) {
          <div class="defilement"><table>
            <thead><tr><th>Dossier</th>@if (auth.gestionnaire()) { <th>Assuré</th> }<th>Nature</th><th>Survenu le</th><th class="droite">Estimation</th><th class="droite">Indemnité</th>@if (auth.gestionnaire()) { <th>Analyse</th> }<th>Statut</th></tr></thead>
            <tbody>@for (s of r.content; track s.id) {
              <tr><td><a [routerLink]="['/sinistres', s.id]">{{ s.numero }}</a></td>@if (auth.gestionnaire()) { <td>{{ s.nomAssure }}</td> }<td>{{ s.type }}</td><td>{{ s.dateSurvenance | jour }}</td>
                <td class="droite nombre">{{ s.montantEstime | euros }}</td><td class="droite nombre">{{ s.montantIndemnise | euros }}</td>
                @if (auth.gestionnaire()) { <td class="petit">{{ s.garantieAcquise ? 'Garanti' : 'Non garanti' }}{{ s.horsDelai ? ', hors délai' : '' }}</td> }
                <td><app-statut [code]="s.statut" /></td></tr>
            }</tbody></table></div>
          @if (!r.content.length) { <p class="vide">Aucun sinistre ne correspond à ces critères.</p> }
          <app-pagination [page]="r.page.number" [total]="r.page.totalPages" (aller)="filtrer({ page: $event })" />
        }
      </div>
    </div>
  `,
})
export class Sinistres {
  private readonly api = inject(ApiService);
  private readonly router = inject(Router);
  readonly auth = inject(AuthService);
  readonly texte = input<string>();
  readonly statut = input<string>();
  readonly page = input<string>();
  readonly resultat = signal<Page<Sinistre> | null>(null);
  readonly erreur = signal('');
  recherche = '';

  constructor() {
    effect(() => {
      this.recherche = this.texte() ?? '';
      const filtres = { texte: this.recherche, statut: this.statut() ?? '', page: this.page() ?? 0 };
      this.api.lire<Page<Sinistre>>('sinistres', filtres).then((r) => { this.resultat.set(r); this.erreur.set(''); }, (e) => this.erreur.set(messageErreur(e)));
    });
  }

  filtrer(m: Record<string, string | number>): void {
    const propres = Object.fromEntries(Object.entries({ page: null, ...m }).map(([k, v]) => [k, v || null]));
    void this.router.navigate([], { queryParams: propres, queryParamsHandling: 'merge' });
  }
}
