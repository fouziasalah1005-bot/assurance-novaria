import { Component, DestroyRef, computed, effect, inject, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ApiService, messageErreur } from '../../core/services/api.service';
import { AuthService } from '../../core/services/auth.service';
import { EurosPipe, JourPipe, LibellePipe } from '../../shared/pipes/format';
import { Contrat } from '../../core/models/modeles';
import { NotificationService } from '../../core/services/notification.service';
import { Statut } from '../../shared/components/statut';
import { Avenants } from './avenants';

@Component({
  selector: 'app-contrat',
  imports: [FormsModule, RouterLink, Statut, Avenants, EurosPipe, JourPipe, LibellePipe],
  template: `
    <div class="page">
      <a routerLink="/contrats">Retour aux contrats</a>
      @if (erreur()) { <p class="alerte" role="alert">{{ erreur() }}</p> }
      @if (contrat(); as c) {
        <div class="entete"><div><h1>{{ c.objetAssure }}</h1><p>{{ c.numero }}, {{ c.nomAssure }}</p></div><app-statut [code]="c.statut" /></div>
        @if (c.statut === 'SUSPENDU') { <p class="alerte rangee"><span>Garanties suspendues depuis le {{ c.suspenduDepuis | jour }} pour impayé.</span><a class="bouton compact" routerLink="/quittances">Voir les quittances</a></p> }
        @if (c.dateFin && c.statut !== 'RESILIE') { <p class="alerte attention">Fin programmée le {{ c.dateFin | jour }}. Le contrat vous couvre jusqu'à cette date.</p> }
        @if (c.statut === 'EN_ATTENTE_SIGNATURE' && !auth.gestionnaire() && c.signatureYousign) {
          <section class="panneau pile"><h2>Signature en attente</h2>
            @if (attente()) { <p role="status">Nous attendons la confirmation de Yousign…</p> }
            @else {
              <p>Vous allez lire et signer votre contrat chez Yousign, notre partenaire de signature électronique (simulé). Vous reviendrez ensuite ici.</p>
              <div><button class="bouton principal" [disabled]="occupe()" (click)="signerAvecYousign()">Signer avec Yousign</button></div>
            }</section>
        } @else if (c.statut === 'EN_ATTENTE_SIGNATURE' && !auth.gestionnaire()) {
          <section class="panneau pile"><h2>Signature en attente</h2>
            @if (codeRecu(); as n) { <p class="alerte attention"><strong>{{ n.titre }}</strong> (SMS simulé)</p> }
            <form class="rangee" (ngSubmit)="agir('signatures', { code })">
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
            @if (c.signeLe) { <p class="petit doux">Signé le {{ c.signeLe | jour: true }}{{ c.documentSigne ? ' avec Yousign' : '' }}</p> }
            @if (c.documentSigne) { <div><button class="bouton" [disabled]="occupe()" (click)="telecharger(c)">Télécharger le contrat signé</button></div> }
          </section>
        </div>
        <app-avenants [contrat]="c" [assure]="!auth.gestionnaire()" (modifie)="recharger()" />
        @if (c.statut === 'ACTIF' || c.statut === 'SUSPENDU') {
          <section class="panneau pile"><h2>Mettre fin au contrat</h2>
            @if (confirmation(); as action) {
              <p>{{ action.question }}</p>
              <div class="rangee"><button class="bouton danger" [disabled]="occupe()" (click)="agir(action.url)">{{ action.libelle }}</button><button class="bouton" (click)="confirmation.set(null)">Garder le contrat</button></div>
            } @else if (c.dateFin) { <p class="doux">La fin du contrat est déjà enregistrée.</p> }
            @else if (auth.gestionnaire()) {
              <p>La résiliation par l'assureur prend effet immédiatement.</p>
              <div><button class="bouton danger" (click)="confirmation.set({ url: 'resiliations', libelle: 'Résilier le contrat', question: 'Résilier ' + c.numero + ' dès aujourd\\'hui ? ' + c.nomAssure + ' ne sera plus couvert.' })">Résilier le contrat</button></div>
            } @else if (c.renonciationPossible) {
              <p>Vous pouvez renoncer sans motif jusqu'au {{ c.finRenonciation | jour }}.</p>
              <div><button class="bouton danger" (click)="confirmation.set({ url: 'renonciations', libelle: 'Renoncer au contrat', question: 'Renoncer à ce contrat ? Vous ne serez plus couvert dès aujourd\\'hui et vos cotisations seront annulées.' })">Renoncer au contrat</button></div>
            } @else if (c.resiliationPossible) {
              <p>Votre contrat a plus d'un an : vous pouvez le résilier à tout moment, avec un mois de préavis.</p>
              <div><button class="bouton danger" (click)="confirmation.set({ url: 'resiliations', libelle: 'Résilier le contrat', question: 'Résilier ce contrat ? Il vous couvrira encore pendant un mois.' })">Résilier le contrat</button></div>
            } @else { <p class="doux">Vous pourrez résilier à tout moment à partir du {{ c.resiliablePartirDu | jour }}.</p> }
          </section>
        }
      }
    </div>
  `,
  styles: `.liste { margin: 0; padding: 0; list-style: none; display: grid; gap: .45rem; } .liste li::before { content: '✓'; color: var(--sapin); font-weight: 700; margin-right: .6rem; } .bas { align-self: flex-end; }`,
})
export class FicheContrat {
  private readonly api = inject(ApiService);
  private readonly notifications = inject(NotificationService);
  readonly auth = inject(AuthService);
  readonly id = input.required<string>();
  /** « retour » quand l'assuré revient de Yousign. */
  readonly signature = input<string>();
  readonly attente = signal(false);
  readonly contrat = signal<Contrat | null>(null);
  readonly erreur = signal('');
  readonly occupe = signal(false);
  readonly confirmation = signal<{ url: string; libelle: string; question: string } | null>(null);
  readonly codeRecu = computed(() => this.notifications.liste().find((n) => n.lien === `/contrats/${this.id()}` && n.titre.startsWith('Code de signature')));
  code = '';
  private quitte = false;

  constructor() {
    effect(() => {
      void this.charger(this.id(), this.signature() === 'retour' ? 8 : 0);
    });
    inject(DestroyRef).onDestroy(() => (this.quitte = true));
  }

  /** Le retour de Yousign ne prouve rien : on relit le contrat jusqu'à ce que le webhook l'ait activé. */
  private async charger(id: string, relectures: number): Promise<void> {
    try {
      for (let essai = 0; !this.quitte && id === this.id(); essai++) {
        const contrat = await this.api.lire<Contrat>(`contrats/${id}`);
        const attendre = contrat.statut === 'EN_ATTENTE_SIGNATURE' && essai < relectures;
        this.attente.set(attendre);
        this.contrat.set(contrat);
        if (!attendre) return;
        await new Promise((suite) => setTimeout(suite, 1500));
      }
    } catch (e) {
      this.attente.set(false);
      this.erreur.set(messageErreur(e));
    }
  }

  recharger(): Promise<void> {
    return this.charger(this.id(), 0);
  }

  signerAvecYousign(): Promise<void> {
    return this.executer(async () => {
      location.assign((await this.api.envoyer<{ lien: string }>(`contrats/${this.id()}/demandes-signature`)).lien);
    });
  }

  telecharger(contrat: Contrat): Promise<void> {
    return this.executer(async () => {
      const url = URL.createObjectURL(await this.api.telecharger(`contrats/${contrat.id}/documents-signes`));
      Object.assign(document.createElement('a'), { href: url, download: `${contrat.numero}.pdf` }).click();
      setTimeout(() => URL.revokeObjectURL(url), 10_000);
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
      await this.api.envoyer(`contrats/${this.id()}/codes-signature`);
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
