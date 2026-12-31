import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ApiService, messageErreur } from '../../core/services/api.service';
import { EurosPipe, JourPipe } from '../../shared/pipes/format';
import { Page, Sinistre } from '../../core/models/modeles';
import { STATUTS, Statut } from '../../shared/components/statut';

interface Contrats { produit: string; statut: string; nombre: number; primes: number }
interface Sinistres { statut: string; nombre: number; indemnites: number }
interface Quittances { statut: string; nombre: number; montant: number }

@Component({
  selector: 'app-pilotage',
  imports: [RouterLink, Statut, EurosPipe, JourPipe],
  template: `
    <div class="page">
      <div class="entete"><div><h1>Pilotage</h1><p>État du portefeuille et dossiers qui attendent une décision.</p></div></div>
      @if (erreur()) { <p class="alerte" role="alert">{{ erreur() }}</p> }
      <section class="indicateurs" aria-label="Indicateurs">
        <a routerLink="/contrats"><span>Contrats actifs</span><strong>{{ actifs().nombre }}</strong><small>{{ actifs().primes | euros }} de primes annuelles</small></a>
        <a routerLink="/sinistres"><span>Sinistres ouverts</span><strong>{{ ouverts() }}</strong><small>dont {{ nombre('DECLARE') }} à prendre en charge</small></a>
        <a routerLink="/quittances"><span>Impayés</span><strong>{{ impayes().montant | euros }}</strong><small>{{ impayes().nombre }} quittance(s) en recouvrement</small></a>
        <a routerLink="/sinistres"><span>Indemnités accordées</span><strong>{{ indemnites() | euros }}</strong><small>depuis l'ouverture</small></a>
      </section>
      <div class="deux">
        <section class="panneau pile" aria-labelledby="t-traiter">
          <h2 id="t-traiter">Sinistres à prendre en charge</h2>
          @for (s of aTraiter(); track s.id) {
            <a class="ligne" [routerLink]="['/sinistres', s.id]">
              <span><strong>{{ s.type }}, {{ s.nomAssure }}</strong><small>{{ s.numero }}, déclaré le {{ s.declareLe | jour }}</small></span>
              @if (s.garantieAcquise) { <span class="petit nombre">{{ s.montantEstime | euros }}</span> } @else { <span class="petit refus">Garantie non acquise</span> }
            </a>
          } @empty { <p class="doux">Aucune déclaration en attente.</p> }
        </section>
        <section class="panneau pile" aria-labelledby="t-repartition">
          <h2 id="t-repartition">Sinistres par statut</h2>
          <ul class="barres">
            @for (b of barres(); track b.statut) {
              <li><a routerLink="/sinistres" [queryParams]="{ statut: b.statut }" [title]="b.libelle + ' : ' + b.nombre">
                <span>{{ b.libelle }}</span><i><b [style.width.%]="b.part"></b></i><em class="nombre">{{ b.nombre }}</em></a></li>
            }
          </ul>
        </section>
      </div>
      <section class="panneau" aria-labelledby="t-portefeuille">
        <h2 id="t-portefeuille">Portefeuille par produit</h2>
        <div class="defilement"><table>
          <thead><tr><th>Produit</th><th>Statut</th><th class="droite">Contrats</th><th class="droite">Primes annuelles</th></tr></thead>
          <tbody>@for (l of contrats(); track l.produit + l.statut) {
            <tr><td>{{ l.produit === 'AUTO' ? 'Auto' : 'Habitation' }}</td><td><app-statut [code]="l.statut" /></td><td class="droite nombre">{{ l.nombre }}</td><td class="droite nombre">{{ l.primes | euros }}</td></tr>
          }</tbody>
        </table></div>
      </section>
    </div>
  `,
  styles: `
    .indicateurs { display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 220px), 1fr)); background: var(--surface); border: 1px solid var(--trait); border-radius: var(--rayon); overflow: hidden; }
    .indicateurs a { display: grid; gap: .15rem; padding: 1.2rem 1.4rem; text-decoration: none; color: inherit; box-shadow: 1px 0 0 var(--trait), 0 1px 0 var(--trait); }
    .indicateurs a:hover { background: var(--sapin-pale); }
    .indicateurs span { font-weight: 600; color: var(--encre-2); font-size: .92rem; }
    .indicateurs strong { font: 700 1.9rem/1.15 var(--titre); }
    .indicateurs small { color: var(--encre-2); }
    .ligne { display: flex; justify-content: space-between; align-items: center; gap: 1rem; text-decoration: none; color: inherit; padding: .7rem 0; border-top: 1px solid var(--trait); }
    .ligne small { display: block; color: var(--encre-2); }
    .ligne:hover strong { color: var(--sapin); }
    .refus { color: var(--rouge); font-weight: 600; }
    .barres { list-style: none; margin: 0; padding: 0; display: grid; gap: .2rem; }
    .barres a { display: grid; grid-template-columns: 8.5rem 1fr 2rem; align-items: center; gap: .8rem; padding: .35rem .4rem; border-radius: 6px; text-decoration: none; color: inherit; font-size: .93rem; }
    .barres a:hover { background: var(--fond); }
    .barres i { height: 14px; border-left: 1px solid var(--trait); }
    .barres b { display: block; height: 100%; background: var(--sapin); border-radius: 0 4px 4px 0; }
    .barres em { font-style: normal; font-weight: 600; text-align: right; }
  `,
})
export class Pilotage {
  private readonly api = inject(ApiService);
  readonly erreur = signal('');
  readonly contrats = signal<Contrats[]>([]);
  private readonly sinistres = signal<Sinistres[]>([]);
  private readonly quittances = signal<Quittances[]>([]);
  readonly aTraiter = signal<Sinistre[]>([]);

  readonly actifs = computed(() => this.contrats().filter((c) => c.statut === 'ACTIF')
    .reduce((t, c) => ({ nombre: t.nombre + c.nombre, primes: t.primes + c.primes }), { nombre: 0, primes: 0 }));
  readonly ouverts = computed(() => ['DECLARE', 'EN_INSTRUCTION', 'EXPERTISE', 'ACCEPTE'].reduce((t, s) => t + this.nombre(s), 0));
  readonly indemnites = computed(() => this.sinistres().reduce((t, s) => t + s.indemnites, 0));
  readonly impayes = computed(() => this.quittances()
    .filter((q) => ['MISE_EN_DEMEURE', 'GARANTIES_SUSPENDUES', 'RESILIATION'].includes(q.statut))
    .reduce((t, q) => ({ nombre: t.nombre + q.nombre, montant: t.montant + q.montant }), { nombre: 0, montant: 0 }));
  readonly barres = computed(() => {
    const statuts = ['DECLARE', 'EN_INSTRUCTION', 'EXPERTISE', 'ACCEPTE', 'REFUSE', 'INDEMNISE'];
    const max = Math.max(1, ...statuts.map((s) => this.nombre(s)));
    return statuts.map((s) => ({ statut: s, libelle: STATUTS[s][0], nombre: this.nombre(s), part: (this.nombre(s) / max) * 100 }));
  });

  constructor() {
    const actions = [
      this.api.lire<Contrats[]>('contrats/indicateurs').then((r) => this.contrats.set(r)),
      this.api.lire<Sinistres[]>('sinistres/indicateurs').then((r) => this.sinistres.set(r)),
      this.api.lire<Quittances[]>('quittances/indicateurs').then((r) => this.quittances.set(r)),
      this.api.lire<Page<Sinistre>>('sinistres', { statut: 'DECLARE', taille: 6 }).then((r) => this.aTraiter.set(r.content)),
    ];
    actions.forEach((a) => a.catch((e) => this.erreur.set(messageErreur(e))));
  }

  nombre(statut: string): number {
    return this.sinistres().find((s) => s.statut === statut)?.nombre ?? 0;
  }
}
