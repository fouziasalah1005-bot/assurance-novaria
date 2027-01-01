import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ApiService, messageErreur } from '../../core/services/api.service';
import { AuthService } from '../../core/services/auth.service';
import { EurosPipe, JourPipe, LibellePipe } from '../../shared/pipes/format';
import { A_PAYER, Contrat, Page, Quittance, Sinistre } from '../../core/models/modeles';
import { Statut } from '../../shared/components/statut';
import { Simulateur } from '../souscription/simulateur';

@Component({
  selector: 'app-accueil-assure',
  imports: [RouterLink, Simulateur, Statut, EurosPipe, JourPipe, LibellePipe],
  template: `
    <div class="page">
      <div class="entete">
        <div><h1>Bonjour {{ auth.prenom() }}</h1><p>Vos contrats, vos sinistres et vos prochains paiements.</p></div>
        <div class="rangee">
          <a class="bouton" routerLink="/sinistres/declarer">Déclarer un sinistre</a>
          <a class="bouton" routerLink="/devis">Mes devis</a>
        </div>
      </div>
      @for (e of erreurs(); track e) { <p class="alerte" role="alert">{{ e }}</p> }
      @if (urgent(); as q) {
        <p class="alerte rangee"><span>L'échéance de {{ q.montant | euros }} du contrat {{ q.numeroContrat }} est impayée : vos garanties sont menacées.</span>
          <a class="bouton compact" routerLink="/quittances">Régler maintenant</a></p>
      }
      <app-simulateur />
      <section class="pile" aria-labelledby="t-contrats">
        <h2 id="t-contrats">Mes contrats</h2>
        <div class="contrats">
          @for (c of enCours(); track c.id) {
            <a class="panneau contrat" [routerLink]="['/contrats', c.id]">
              <span class="rangee entre"><small>{{ c.produit | libelle }}, {{ c.libelleFormule }}</small><app-statut [code]="c.statut" /></span>
              <strong>{{ c.objetAssure }}</strong>
              <span class="doux petit nombre">{{ c.montantEcheance | euros }}, paiement {{ (c.fractionnement | libelle).toLowerCase() }}</span>
            </a>
          } @empty {
            @if (pret()) { <div class="panneau vide">Vous n'avez pas encore de contrat. Simulez un devis ci-dessus pour commencer.</div> }
          }
        </div>
      </section>
      <div class="deux">
        <section class="panneau pile" aria-labelledby="t-sinistres">
          <h2 id="t-sinistres">Sinistres récents</h2>
          @for (s of sinistres(); track s.id) {
            <a class="ligne" [routerLink]="['/sinistres', s.id]"><span><strong>{{ s.type }}</strong><small>{{ s.dateSurvenance | jour }}, {{ s.numero }}</small></span><app-statut [code]="s.statut" /></a>
          } @empty { <p class="doux">Aucun sinistre déclaré.</p> }
        </section>
        <section class="panneau pile" aria-labelledby="t-paiements">
          <h2 id="t-paiements">À payer</h2>
          @for (q of aPayer(); track q.id) {
            <a class="ligne" routerLink="/quittances"><span><strong class="nombre">{{ q.montant | euros }}</strong><small>Échéance du {{ q.dateEcheance | jour }}</small></span><app-statut [code]="q.statut" /></a>
          } @empty { <p class="doux">Vous êtes à jour de vos cotisations.</p> }
        </section>
      </div>
    </div>
  `,
  styles: `
    .contrats { display: grid; grid-template-columns: repeat(auto-fill, minmax(min(100%, 300px), 1fr)); gap: 1rem; }
    .contrat { display: grid; gap: .5rem; text-decoration: none; color: inherit; border-top: 4px solid var(--sapin); }
    .contrat:hover { border-color: var(--sapin); }
    .contrat strong { font: 650 1.15rem/1.25 var(--titre); }
    .entre { justify-content: space-between; }
    .ligne { display: flex; justify-content: space-between; align-items: center; gap: 1rem; text-decoration: none; color: inherit; padding: .7rem 0; border-top: 1px solid var(--trait); }
    .ligne small { display: block; color: var(--encre-2); }
    .ligne:hover strong { color: var(--sapin); }
  `,
})
export class AccueilAssure {
  private readonly api = inject(ApiService);
  readonly auth = inject(AuthService);
  readonly pret = signal(false);
  readonly erreurs = signal<string[]>([]);
  private readonly contrats = signal<Contrat[]>([]);
  private readonly quittances = signal<Quittance[]>([]);
  readonly sinistres = signal<Sinistre[]>([]);
  readonly enCours = computed(() => this.contrats().filter((c) => c.statut !== 'RESILIE'));
  readonly aPayer = computed(() => this.quittances().filter((q) => A_PAYER.includes(q.statut)).slice(0, 4));
  readonly urgent = computed(() => this.aPayer().find((q) => q.statut !== 'EMISE'));

  constructor() {
    // Chargements indépendants : un service arrêté ne vide pas toute la page
    void Promise.all([
      this.charger(async () => this.contrats.set((await this.api.lire<Page<Contrat>>('contrats')).content)),
      this.charger(async () => this.sinistres.set((await this.api.lire<Page<Sinistre>>('sinistres', { taille: 4 })).content)),
      this.charger(async () => this.quittances.set((await this.api.lire<Page<Quittance>>('quittances', { taille: 50 })).content)),
    ]).then(() => this.pret.set(true));
  }

  private async charger(action: () => Promise<void>): Promise<void> {
    try {
      await action();
    } catch (e) {
      this.erreurs.update((l) => [...new Set([...l, messageErreur(e)])]);
    }
  }
}
