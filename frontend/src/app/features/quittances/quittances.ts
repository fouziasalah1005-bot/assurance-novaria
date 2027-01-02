import { Component, effect, inject, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { ApiService, messageErreur } from '../../core/services/api.service';
import { AuthService } from '../../core/services/auth.service';
import { EurosPipe, JourPipe } from '../../shared/pipes/format';
import { A_PAYER, Page, Quittance } from '../../core/models/modeles';
import { Pagination } from '../../shared/components/pagination';
import { Statut } from '../../shared/components/statut';

@Component({
  selector: 'app-quittances',
  imports: [FormsModule, RouterLink, Statut, Pagination, EurosPipe, JourPipe],
  template: `
    <div class="page">
      <div class="entete"><div><h1>{{ auth.gestionnaire() ? 'Quittances' : 'Mes paiements' }}</h1><p>Le paiement est simulé : aucune somme n'est débitée.</p></div>
        @if (auth.gestionnaire()) { <a class="bouton" routerLink="/traitements">Traitements de masse</a> }</div>
      @if (message()) { <p class="alerte ok" role="status">{{ message() }}</p> }
      @if (erreur()) { <p class="alerte" role="alert">{{ erreur() }}</p> }
      <div class="panneau pile">
        <form class="champs" (ngSubmit)="filtrer({ texte: recherche })">
          <label class="champ">Rechercher<input name="texte" type="search" [(ngModel)]="recherche" placeholder="Quittance, contrat ou assuré, puis Entrée" /></label>
          <label class="champ">Statut<select name="statut" [ngModel]="statut() ?? ''" (ngModelChange)="filtrer({ statut: $event })">
            <option value="">Tous</option><option value="EMISE">À payer</option><option value="MISE_EN_DEMEURE">Mise en demeure</option><option value="GARANTIES_SUSPENDUES">Garanties suspendues</option><option value="RESILIATION">Résiliation</option><option value="PAYEE">Payée</option><option value="ANNULEE">Annulée</option></select></label>
          @if (auth.gestionnaire()) { <label class="case bas"><input type="checkbox" name="charge" [ngModel]="charge() === 'true'" (ngModelChange)="filtrer({ charge: $event ? 'true' : '' })" />Inclure le portefeuille fictif de volume</label> }
        </form>
        @if (resultat(); as r) {
          <div class="defilement"><table>
            <thead><tr><th>Quittance</th><th>Contrat</th>@if (auth.gestionnaire()) { <th>Assuré</th> }<th>Période</th><th>Échéance</th><th class="droite">Montant</th><th>Statut</th><th></th></tr></thead>
            <tbody>@for (q of r.content; track q.id) {
              <tr><td>{{ q.numero }}</td><td>{{ q.numeroContrat }}</td>@if (auth.gestionnaire()) { <td>{{ q.nomAssure }}</td> }<td>{{ q.periodeDebut | jour }} au {{ q.periodeFin | jour }}</td><td>{{ q.dateEcheance | jour }}</td>
                <td class="droite nombre">{{ q.montant | euros }}</td><td><app-statut [code]="q.statut" /></td>
                <td class="droite">@if (aPayer.includes(q.statut)) { <button class="bouton compact" [disabled]="occupe()" (click)="payer(q)">{{ auth.gestionnaire() ? 'Encaisser' : 'Payer' }}</button> }</td></tr>
            }</tbody></table></div>
          @if (!r.content.length) { <p class="vide">Aucune quittance ne correspond à ces critères.</p> }
          <app-pagination [page]="r.page.number" [total]="r.page.totalPages" (aller)="filtrer({ page: $event })" />
        }
      </div>
    </div>
  `,
  styles: `.bas { align-self: end; padding-bottom: .7rem; }`,
})
export class Quittances {
  private readonly api = inject(ApiService);
  private readonly router = inject(Router);
  readonly auth = inject(AuthService);
  readonly aPayer = A_PAYER;
  readonly texte = input<string>();
  readonly statut = input<string>();
  readonly page = input<string>();
  readonly charge = input<string>();
  readonly resultat = signal<Page<Quittance> | null>(null);
  readonly erreur = signal('');
  readonly message = signal('');
  readonly occupe = signal(false);
  recherche = '';

  constructor() {
    effect(() => {
      this.recherche = this.texte() ?? '';
      const filtres = { texte: this.recherche, statut: this.statut() ?? '', page: this.page() ?? 0, charge: this.charge() ?? 'false' };
      this.api.lire<Page<Quittance>>('quittances', filtres).then((r) => { this.resultat.set(r); this.erreur.set(''); }, (e) => this.erreur.set(messageErreur(e)));
    });
  }

  async payer(q: Quittance): Promise<void> {
    this.occupe.set(true);
    this.erreur.set('');
    this.message.set('');
    try {
      const payee = await this.api.envoyer<Quittance>(`quittances/${q.id}/paiements`);
      this.resultat.update((r) => r && { ...r, content: r.content.map((x) => (x.id === payee.id ? payee : x)) });
      this.message.set(`Paiement de la quittance ${q.numero} enregistré.${q.statut === 'GARANTIES_SUSPENDUES' ? ' Le contrat sera rétabli dans quelques secondes.' : ''}`);
    } catch (e) {
      this.erreur.set(messageErreur(e));
    } finally {
      this.occupe.set(false);
    }
  }

  filtrer(m: Record<string, string | number>): void {
    const propres = Object.fromEntries(Object.entries({ page: null, ...m }).map(([k, v]) => [k, v || null]));
    void this.router.navigate([], { queryParams: propres, queryParamsHandling: 'merge' });
  }
}
