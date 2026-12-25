import { Component, DestroyRef, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Api, messageErreur } from '../coeur/api';
import { EurosPipe, JourPipe, LibellePipe, NombrePipe, isoJour } from '../coeur/format';
import { Execution } from '../coeur/modeles';
import { Statut } from '../ui/statut';

interface Suivi { contratsActifs: number; executions: Execution[] }

@Component({
  selector: 'app-traitements',
  imports: [FormsModule, RouterLink, Statut, EurosPipe, JourPipe, LibellePipe, NombrePipe],
  template: `
    <div class="page">
      <div class="entete"><div><h1>Traitements de masse</h1><p>Spring Batch traite {{ suivi()?.contratsActifs ?? 0 | nombre }} contrats actifs, par lots de 500. Ces traitements s'exécutent aussi automatiquement la nuit.</p></div></div>
      @if (erreur()) { <p class="alerte" role="alert">{{ erreur() }}</p> }
      @if (message()) { <p class="alerte ok" role="status">{{ message() }}</p> }
      <div class="deux trois">
        <form class="panneau pile" (ngSubmit)="lancer('generation?periode=' + periode + '&incident=' + incident)"><h2>Générer les quittances</h2><p class="petit doux">Crée une quittance et un appel de cotisation pour chaque échéance du mois. Relancer le même mois ne facture jamais deux fois.</p>
          <label class="champ">Mois à facturer<input type="month" name="periode" [(ngModel)]="periode" required /></label>
          <label class="champ">Simuler un incident<select name="incident" [(ngModel)]="incident"><option value="AUCUN">Aucun</option><option value="ERREUR_PASSAGERE">Erreur passagère (retry)</option><option value="PANNE">Panne au 5e lot (reprise)</option></select><small>Il faut au moins 2 001 contrats actifs</small></label><button class="bouton principal" [disabled]="occupe() || !periode">Lancer la génération</button></form>
        <form class="panneau pile" (ngSubmit)="lancer('relances?date=' + date)"><h2>Relancer les impayés</h2><p class="petit doux">Mise en demeure après 10 jours, suspension 30 jours plus tard, puis résiliation après 10 jours. Une étape par exécution.</p>
          <label class="champ">Date de traitement<input type="date" name="date" [(ngModel)]="date" required /></label><button class="bouton principal" [disabled]="occupe() || !date">Lancer les relances</button></form>
        <form class="panneau pile" (ngSubmit)="charger()"><h2>Tester le volume</h2><p class="petit doux">Ajoute des contrats fictifs au quittancement. Un sur 1 000 contient une anomalie, pour montrer qu'elle ne bloque pas le lot.</p>
          <label class="champ">Contrats à ajouter<select name="nombre" [(ngModel)]="nombre"><option [ngValue]="1000">1 000</option><option [ngValue]="5000">5 000</option><option [ngValue]="20000">20 000</option></select></label><button class="bouton" [disabled]="occupe()">Ajouter au portefeuille</button></form>
      </div>
      <section class="panneau pile"><h2>Dernières exécutions</h2>
        <div class="defilement"><table><thead><tr><th>Traitement</th><th>Paramètre</th><th>Début</th><th class="droite">Durée</th><th class="droite">Lus</th><th class="droite">Créées</th><th class="droite">Sans échéance</th><th class="droite">Anomalies</th><th class="droite">Total du mois</th><th>Statut</th></tr></thead>
          <tbody>@for (e of suivi()?.executions ?? []; track e.id) {
            <tr><td>{{ e.traitement | libelle }}</td><td>{{ e.parametre }}</td><td>{{ e.debut | jour: true }}</td><td class="droite nombre">{{ duree(e) }}</td><td class="droite nombre">{{ e.lus | nombre }}</td><td class="droite nombre">{{ e.traitement === 'relancesImpayes' ? '–' : (e.creees | nombre) }}</td><td class="droite nombre">{{ e.traitement === 'relancesImpayes' ? '–' : (e.sansEcheance | nombre) }}</td><td class="droite nombre">{{ e.anomalies }}</td><td class="droite nombre">{{ e.montant === null ? '–' : (e.montant | euros) }}</td><td><app-statut [code]="e.statut" />
              @if (e.reprise) { <small>Reprise après incident</small> }
              @if (e.nouveauxEssais) { <small>{{ e.nouveauxEssais }} lot rejoué</small> }
              @if (e.cause) { <small>{{ e.cause }}</small> }
              @if (e.reprenable) { <button class="bouton compact" [disabled]="occupe()" (click)="lancer(e.id + '/reprise')" [attr.aria-label]="'Reprendre le traitement ' + e.id">Reprendre</button> }</td></tr>
          }</tbody></table></div>
        @if (suivi() && !suivi()!.executions.length) { <p class="vide">Aucun traitement lancé pour le moment.</p> }
        <a routerLink="/quittances">Voir les quittances</a>
      </section>
    </div>
  `,
  styles: `.trois { grid-template-columns: repeat(auto-fit, minmax(min(100%, 280px), 1fr)); align-items: stretch; } .trois form { align-content: start; } td small { display: block; color: var(--encre-2); margin-top: .25rem; max-width: 190px; } td .bouton { margin-top: .4rem; }`,
})
export class Traitements {
  private readonly api = inject(Api);
  readonly suivi = signal<Suivi | null>(null);
  readonly erreur = signal('');
  readonly message = signal('');
  readonly occupe = signal(false);
  periode = isoJour().slice(0, 7);
  date = isoJour();
  nombre = 5000;
  incident = 'AUCUN';

  constructor() {
    void this.actualiser();
    // Suivi rapproché uniquement tant qu'un traitement est en cours
    const horloge = setInterval(() => {
      if (this.suivi()?.executions.some((e) => !e.fin)) void this.actualiser();
    }, 1000);
    inject(DestroyRef).onDestroy(() => clearInterval(horloge));
  }

  duree(e: Execution): string {
    if (!e.debut || !e.fin) return '…';
    return `${((new Date(e.fin).getTime() - new Date(e.debut).getTime()) / 1000).toFixed(1).replace('.', ',')} s`;
  }

  lancer(chemin: string): Promise<void> {
    return this.executer(async () => {
      await this.api.envoyer(`quittances/traitements/${chemin}`);
    });
  }

  charger(): Promise<void> {
    return this.executer(async () => {
      const r = await this.api.envoyer<{ ajoutes: number }>(`quittances/traitements/portefeuille-charge?nombre=${this.nombre}`);
      this.message.set(`${r.ajoutes} contrats fictifs ajoutés. Lancez maintenant la génération.`);
    });
  }

  private async actualiser(): Promise<void> {
    try {
      this.suivi.set(await this.api.lire<Suivi>('quittances/traitements'));
    } catch (e) {
      this.erreur.set(messageErreur(e));
    }
  }

  private async executer(action: () => Promise<void>): Promise<void> {
    this.occupe.set(true);
    this.erreur.set('');
    this.message.set('');
    try {
      await action();
      await this.actualiser();
    } catch (e) {
      this.erreur.set(messageErreur(e));
    } finally {
      this.occupe.set(false);
    }
  }
}
