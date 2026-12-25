import { Component, computed, effect, inject, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Api, messageErreur } from '../coeur/api';
import { Auth } from '../coeur/auth';
import { EurosPipe, JourPipe, LibellePipe } from '../coeur/format';
import { Contrat } from '../coeur/modeles';
import { Notifications } from '../coeur/notifications';
import { Statut } from '../ui/statut';

@Component({
  selector: 'app-contrat',
  imports: [FormsModule, RouterLink, Statut, EurosPipe, JourPipe, LibellePipe],
  template: `
    <div class="page">
      <a routerLink="/contrats">Retour aux contrats</a>
      @if (erreur()) { <p class="alerte" role="alert">{{ erreur() }}</p> }
      @if (contrat(); as c) {
        <div class="entete"><div><h1>{{ c.objetAssure }}</h1><p>{{ c.numero }}, {{ c.nomAssure }}</p></div><app-statut [code]="c.statut" /></div>
        @if (c.statut === 'SUSPENDU') { <p class="alerte rangee"><span>Garanties suspendues depuis le {{ c.suspenduDepuis | jour }} pour impayé.</span><a class="bouton compact" routerLink="/quittances">Voir les quittances</a></p> }
        @if (c.dateFin && c.statut !== 'RESILIE') { <p class="alerte attention">Fin programmée le {{ c.dateFin | jour }}. Le contrat vous couvre jusqu'à cette date.</p> }
        @if (c.statut === 'EN_ATTENTE_SIGNATURE' && !auth.gestionnaire()) {
          <section class="panneau pile"><h2>Signature en attente</h2>
            @if (codeRecu(); as n) { <p class="alerte attention"><strong>{{ n.titre }}</strong> (SMS simulé)</p> }
            <form class="rangee" (ngSubmit)="agir('signature', { code })">
              <label class="champ">Code reçu<input name="code" [(ngModel)]="code" maxlength="6" inputmode="numeric" autocomplete="one-time-code" /></label>
              <button class="bouton principal bas" [disabled]="occupe() || code.length !== 6">Signer</button>
              <button type="button" class="bouton bas" [disabled]="occupe()" (click)="nouveauCode()">Recevoir un nouveau code</button>
            </form></section>
        }
        <div class="deux">
          <section class="panneau pile"><h2>Conditions</h2>
            <dl class="fiche">
              <dt>Produit</dt><dd>{{ c.produit | libelle }}, {{ c.libelleFormule }}</dd><dt>Début</dt><dd>{{ c.dateEffet | jour }}</dd>
              @if (c.dateFin) { <dt>Fin</dt><dd>{{ c.dateFin | jour }}</dd><dt>Motif</dt><dd>{{ c.motifFin | libelle }}</dd> }
              <dt>Prime annuelle</dt><dd>{{ c.primeTtc | euros }}</dd><dt>Échéance</dt><dd>{{ c.montantEcheance | euros }}, {{ c.fractionnement | libelle }}</dd>
              <dt>Franchise</dt><dd>{{ c.franchise | euros }}</dd><dt>Prélèvement</dt><dd>IBAN terminant par {{ c.ibanFin }}</dd>
            </dl></section>
          <section class="panneau pile"><h2>Garanties incluses</h2><ul class="liste">@for (g of c.garanties; track g) { <li>{{ g | libelle }}</li> }</ul>
            @if (c.signeLe) { <p class="petit doux">Signé le {{ c.signeLe | jour: true }}</p> }
          </section>
        </div>
        @if (c.statut === 'ACTIF' || c.statut === 'SUSPENDU') {
          <section class="panneau pile"><h2>Mettre fin au contrat</h2>
            @if (confirmation(); as action) {
              <p>{{ action.question }}</p>
              <div class="rangee"><button class="bouton danger" [disabled]="occupe()" (click)="agir(action.url)">{{ action.libelle }}</button><button class="bouton" (click)="confirmation.set(null)">Garder le contrat</button></div>
            } @else if (c.dateFin) { <p class="doux">La fin du contrat est déjà enregistrée.</p> }
            @else if (auth.gestionnaire()) {
              <p>La résiliation par l'assureur prend effet immédiatement.</p>
              <div><button class="bouton danger" (click)="confirmation.set({ url: 'resiliation', libelle: 'Résilier le contrat', question: 'Résilier ' + c.numero + ' dès aujourd\\'hui ? ' + c.nomAssure + ' ne sera plus couvert.' })">Résilier le contrat</button></div>
            } @else if (c.renonciationPossible) {
              <p>Vous pouvez renoncer sans motif jusqu'au {{ c.finRenonciation | jour }}.</p>
              <div><button class="bouton danger" (click)="confirmation.set({ url: 'renonciation', libelle: 'Renoncer au contrat', question: 'Renoncer à ce contrat ? Vous ne serez plus couvert dès aujourd\\'hui et vos cotisations seront annulées.' })">Renoncer au contrat</button></div>
            } @else if (c.resiliationPossible) {
              <p>Votre contrat a plus d'un an : vous pouvez le résilier à tout moment, avec un mois de préavis.</p>
              <div><button class="bouton danger" (click)="confirmation.set({ url: 'resiliation', libelle: 'Résilier le contrat', question: 'Résilier ce contrat ? Il vous couvrira encore pendant un mois.' })">Résilier le contrat</button></div>
            } @else { <p class="doux">Vous pourrez résilier à tout moment à partir du {{ c.resiliablePartirDu | jour }}.</p> }
          </section>
        }
      }
    </div>
  `,
  styles: `.liste { margin: 0; padding: 0; list-style: none; display: grid; gap: .45rem; } .liste li::before { content: '✓'; color: var(--sapin); font-weight: 700; margin-right: .6rem; } .bas { align-self: flex-end; }`,
})
export class FicheContrat {
  private readonly api = inject(Api);
  private readonly notifications = inject(Notifications);
  readonly auth = inject(Auth);
  readonly id = input.required<string>();
  readonly contrat = signal<Contrat | null>(null);
  readonly erreur = signal('');
  readonly occupe = signal(false);
  readonly confirmation = signal<{ url: string; libelle: string; question: string } | null>(null);
  readonly codeRecu = computed(() => this.notifications.liste().find((n) => n.lien === `/contrats/${this.id()}` && n.titre.startsWith('Code de signature')));
  code = '';

  constructor() {
    effect(() => {
      this.api.lire<Contrat>(`contrats/${this.id()}`).then((c) => this.contrat.set(c), (e) => this.erreur.set(messageErreur(e)));
    });
  }

  agir(action: string, corps: unknown = {}): Promise<void> {
    return this.executer(async () => {
      this.contrat.set(await this.api.envoyer<Contrat>(`contrats/${this.id()}/${action}`, corps));
      this.confirmation.set(null);
    });
  }

  nouveauCode(): Promise<void> {
    return this.executer(async () => {
      await this.api.envoyer(`contrats/${this.id()}/code-signature`);
      setTimeout(() => void this.notifications.rafraichir(), 1200);
    });
  }

  private async executer(action: () => Promise<void>): Promise<void> {
    this.occupe.set(true);
    this.erreur.set('');
    try {
      await action();
    } catch (e) {
      this.erreur.set(messageErreur(e));
    } finally {
      this.occupe.set(false);
    }
  }
}
