import { Component, computed, effect, inject, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { ApiService, messageErreur } from '../../core/services/api.service';
import { Dossier, Indicateur, Page, StatutDossier } from '../../core/models/modeles';
import { EurosPipe, JourPipe } from '../../shared/pipes/format';
import { Pagination } from '../../shared/components/pagination';
import { STATUTS, Statut } from '../../shared/components/statut';

@Component({
  selector: 'app-dossiers',
  imports: [FormsModule, RouterLink, Statut, Pagination, EurosPipe, JourPipe],
  template: `
    <div class="page">
      <div class="entete"><div><h1>Dossiers</h1><p>Sinistres déclarés par les assurés dans Novaria.</p></div></div>
      <nav class="compteurs" aria-label="Filtrer par statut">
        <button [class.choisi]="!statut()" [attr.aria-pressed]="!statut()" (click)="filtrer({ statut: '' })"><strong>{{ total() }}</strong>Tous</button>
        @for (s of statuts; track s) {
          <button [class.choisi]="statut() === s" [attr.aria-pressed]="statut() === s" (click)="filtrer({ statut: s })"><strong>{{ nombre(s) }}</strong>{{ libelle(s) }}</button>
        }
      </nav>
      <div class="panneau pile">
        <form class="recherche" (ngSubmit)="filtrer({ texte: recherche })">
          <label class="champ">Rechercher<input name="texte" type="search" [(ngModel)]="recherche" placeholder="Dossier, contrat ou assuré, puis Entrée" /></label>
          <p class="doux petit">Indemnités accordées : <strong>{{ indemnites() | euros }}</strong></p>
        </form>
        @if (erreur()) { <p class="alerte" role="alert">{{ erreur() }}</p> }
        @if (resultat(); as r) {
          <div class="defilement"><table>
            <thead><tr><th>Dossier</th><th>Assuré</th><th>Nature</th><th>Déclaré le</th><th class="droite">Estimation</th><th>Garantie</th><th>Statut</th></tr></thead>
            <tbody>@for (d of r.content; track d.id) {
              <tr><td><a [routerLink]="['/dossiers', d.id]">{{ d.numero }}</a></td><td>{{ d.nomAssure }}</td><td>{{ d.type }}</td><td>{{ d.declareLe | jour }}</td>
                <td class="droite nombre">{{ d.montantEstime | euros }}</td>
                <td class="petit" [class.refus]="!d.garantieAcquise">{{ d.garantieAcquise ? 'Acquise' : 'Non acquise' }}{{ d.horsDelai ? ', hors délai' : '' }}</td>
                <td><app-statut [code]="d.statut" /></td></tr>
            }</tbody></table></div>
          @if (!r.content.length) { <p class="vide">Aucun dossier ne correspond à ces critères.</p> }
          <app-pagination [page]="r.page.number" [total]="r.page.totalPages" (aller)="filtrer({ page: $event })" />
        }
      </div>
    </div>
  `,
  styles: `
    .compteurs { display: grid; grid-template-columns: repeat(auto-fit, minmax(140px, 1fr)); gap: .7rem; }
    .compteurs button { display: grid; gap: .1rem; align-content: start; text-align: left; padding: .9rem 1rem; border: 1px solid var(--trait); border-radius: var(--rayon); background: var(--surface); color: var(--encre-2); font-size: .9rem; cursor: pointer; }
    .compteurs strong { font: 700 1.7rem/1.1 var(--titre); color: var(--encre); }
    .compteurs button:hover { border-color: var(--marque); }
    .compteurs .choisi { border-color: var(--marque); background: var(--marque-pale); color: var(--marque-fonce); }
    .recherche { display: flex; flex-wrap: wrap; gap: 1rem; align-items: end; justify-content: space-between; }
    .recherche .champ { flex: 1 1 280px; max-width: 460px; }
    .refus { color: var(--rouge); font-weight: 600; }
  `,
})
export class Dossiers {
  private readonly api = inject(ApiService);
  private readonly router = inject(Router);
  readonly texte = input<string>();
  readonly statut = input<string>();
  readonly page = input<string>();
  readonly statuts = Object.keys(STATUTS) as StatutDossier[];
  readonly resultat = signal<Page<Dossier> | null>(null);
  private readonly indicateurs = signal<Indicateur[]>([]);
  readonly erreur = signal('');
  readonly total = computed(() => this.indicateurs().reduce((t, i) => t + i.nombre, 0));
  readonly indemnites = computed(() => this.indicateurs().reduce((t, i) => t + i.indemnites, 0));
  recherche = '';

  constructor() {
    effect((nettoyer) => {
      this.recherche = this.texte() ?? '';
      const filtres = { texte: this.recherche, statut: this.statut() ?? '', page: this.page() ?? 0 };
      void this.charger(filtres);
      // Une déclaration faite dans Novaria apparaît sans recharger la page
      const minuterie = setInterval(() => { if (!document.hidden) void this.charger(filtres); }, 5000);
      nettoyer(() => clearInterval(minuterie));
    });
  }

  nombre(statut: StatutDossier): number {
    return this.indicateurs().find((i) => i.statut === statut)?.nombre ?? 0;
  }

  libelle(statut: StatutDossier): string {
    return STATUTS[statut][0];
  }

  filtrer(m: Record<string, string | number>): void {
    const propres = Object.fromEntries(Object.entries({ page: null, ...m }).map(([k, v]) => [k, v || null]));
    void this.router.navigate([], { queryParams: propres, queryParamsHandling: 'merge' });
  }

  private async charger(filtres: Record<string, string | number>): Promise<void> {
    try {
      const [resultat, indicateurs] = await Promise.all([
        this.api.lire<Page<Dossier>>('dossiers', filtres), this.api.lire<Indicateur[]>('dossiers/indicateurs'),
      ]);
      // Une réponse arrivée après un changement de filtre ne remplace pas la bonne liste
      if (filtres['statut'] !== (this.statut() ?? '') || filtres['texte'] !== (this.texte() ?? '')) return;
      this.resultat.set(resultat);
      this.indicateurs.set(indicateurs);
      this.erreur.set('');
    } catch (e) {
      this.erreur.set(messageErreur(e));
    }
  }
}
