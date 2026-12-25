import { Component, computed, inject, signal } from '@angular/core';
import { FormsModule, NgForm } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Api, messageErreur } from '../coeur/api';
import { corpsDemande, demandeVierge } from '../coeur/exemples';
import { EurosPipe, JourPipe, LibellePipe, isoJour } from '../coeur/format';
import { DemandeTarif, Devis, Formule, Produit, Tarif } from '../coeur/modeles';

interface Offre { formule: Formule; tarif: Tarif }

/** Simulation rapide de l'accueil : comparer les formules, puis enregistrer un devis. */
@Component({
  selector: 'app-simulateur',
  imports: [FormsModule, RouterLink, EurosPipe, JourPipe, LibellePipe],
  template: `
    <section class="panneau pile" aria-labelledby="t-simulation">
      <div class="rangee entre">
        <div><h2 id="t-simulation">Simuler un devis</h2><p class="doux petit">Comparez les prix, puis enregistrez votre devis. Il reste valable 30 jours.</p></div>
        <div class="bascule" role="group" aria-label="Que souhaitez-vous assurer ?">
          <button type="button" [attr.aria-pressed]="demande().produit === 'AUTO'" (click)="choisir('AUTO')">Une voiture</button>
          <button type="button" [attr.aria-pressed]="demande().produit === 'HABITATION'" (click)="choisir('HABITATION')">Un logement</button>
        </div>
      </div>
      @if (devis(); as d) {
        <div class="alerte ok pile" role="status">
          <p><strong>Devis {{ d.reference }} enregistré.</strong> {{ d.objetAssure }}, {{ d.montantEcheance | euros }} {{ periodicite() }}. Prix garanti jusqu'au {{ d.expireLe | jour }}.</p>
          <div class="rangee">
            <a class="bouton principal" routerLink="/souscription" [queryParams]="{ devis: d.id }">Continuer vers la signature</a>
            <a class="bouton" routerLink="/devis">Voir mes devis</a>
            <button type="button" class="bouton" (click)="recommencer()">Faire une autre simulation</button>
          </div>
        </div>
      } @else {
        <form #f="ngForm" class="pile" (ngSubmit)="simuler(f)" novalidate>
          @if (demande().produit === 'AUTO') {
            @let a = demande().auto!;
            <div class="champs serre">
              <label class="champ">Véhicule<input name="vehicule" [ngModel]="a.vehicule" (ngModelChange)="auto({ vehicule: $event })" required maxlength="80" placeholder="Marque et modèle" /></label>
              <label class="champ">Valeur (€)<input type="number" name="valeur" [ngModel]="a.valeur" (ngModelChange)="auto({ valeur: $event })" required min="500" max="150000" /></label>
              <label class="champ">Code postal<input name="cpAuto" [ngModel]="a.codePostal" (ngModelChange)="auto({ codePostal: $event })" required pattern="[0-9]{5}" inputmode="numeric" maxlength="5" /></label>
              <label class="champ">Date de naissance<input type="date" name="naissance" [ngModel]="a.dateNaissance" (ngModelChange)="auto({ dateNaissance: $event })" required [max]="aujourdhui" /></label>
              <label class="champ">Date du permis<input type="date" name="permis" [ngModel]="a.datePermis" (ngModelChange)="auto({ datePermis: $event })" required [max]="aujourdhui" /></label>
              <label class="champ">Bonus-malus<input type="number" name="crm" [ngModel]="a.bonusMalus" (ngModelChange)="auto({ bonusMalus: $event })" required min="0.5" max="3.5" step="0.01" /></label>
            </div>
            <details [open]="invalide()">
              <summary>Pris en compte : {{ a.puissanceFiscale }} CV, {{ a.sinistresResponsables || 'aucun' }} accident responsable, {{ a.resiliePourNonPaiement ? 'contrat déjà résilié' : 'pas de résiliation' }} pour non-paiement. <span>Modifier</span></summary>
              <div class="champs serre">
                <label class="champ">Puissance fiscale (CV)<input type="number" name="puissance" [ngModel]="a.puissanceFiscale" (ngModelChange)="auto({ puissanceFiscale: $event })" required min="1" max="60" /></label>
                <label class="champ">Accidents responsables sur 3 ans<input type="number" name="accidents" [ngModel]="a.sinistresResponsables" (ngModelChange)="auto({ sinistresResponsables: $event })" required min="0" max="20" /></label>
              </div>
              <label class="case"><input type="checkbox" name="npAuto" [ngModel]="a.resiliePourNonPaiement" (ngModelChange)="auto({ resiliePourNonPaiement: $event })" />Un assureur a résilié mon contrat pour non-paiement dans les 24 derniers mois</label>
            </details>
          } @else {
            @let h = demande().habitation!;
            <div class="champs serre">
              <label class="champ">Logement<select name="type" [ngModel]="h.typeLogement" (ngModelChange)="habitation({ typeLogement: $event })"><option value="APPARTEMENT">Appartement</option><option value="MAISON">Maison</option></select></label>
              <label class="champ">Vous êtes<select name="occupation" [ngModel]="h.occupation" (ngModelChange)="habitation({ occupation: $event })"><option value="LOCATAIRE">Locataire</option><option value="PROPRIETAIRE">Propriétaire occupant</option></select></label>
              <label class="champ">Surface (m²)<input type="number" name="surface" [ngModel]="h.surface" (ngModelChange)="habitation({ surface: $event })" required min="9" max="1000" /></label>
              <label class="champ">Code postal<input name="cpHab" [ngModel]="h.codePostal" (ngModelChange)="habitation({ codePostal: $event })" required pattern="[0-9]{5}" inputmode="numeric" maxlength="5" /></label>
              <label class="champ">Valeur de vos biens (€)<input type="number" name="capital" [ngModel]="h.capitalMobilier" (ngModelChange)="habitation({ capitalMobilier: $event })" required min="1000" max="200000" /></label>
            </div>
            <details [open]="invalide()">
              <summary>Pris en compte : {{ h.sinistres || 'aucun' }} sinistre sur 3 ans, {{ h.alarme ? 'avec' : 'sans' }} alarme, {{ h.resiliePourNonPaiement ? 'contrat déjà résilié' : 'pas de résiliation' }} pour non-paiement. <span>Modifier</span></summary>
              <div class="champs serre"><label class="champ">Sinistres sur 3 ans<input type="number" name="sinistres" [ngModel]="h.sinistres" (ngModelChange)="habitation({ sinistres: $event })" required min="0" max="20" /></label></div>
              <label class="case"><input type="checkbox" name="alarme" [ngModel]="h.alarme" (ngModelChange)="habitation({ alarme: $event })" />Le logement est équipé d'une alarme</label>
              <label class="case"><input type="checkbox" name="npHab" [ngModel]="h.resiliePourNonPaiement" (ngModelChange)="habitation({ resiliePourNonPaiement: $event })" />Un assureur a résilié mon contrat pour non-paiement dans les 24 derniers mois</label>
            </details>
          }
          @if (invalide()) { <p class="alerte" role="alert">Complétez ou corrigez les champs signalés en rouge.</p> }
          <div class="rangee bas">
            <label class="champ">Paiement<select name="rythme" [ngModel]="demande().fractionnement" (ngModelChange)="modifier({ fractionnement: $event })">
              <option value="MENSUEL">Mensuel (+5 %)</option><option value="TRIMESTRIEL">Trimestriel (+3 %)</option><option value="SEMESTRIEL">Semestriel (+2 %)</option><option value="ANNUEL">Annuel, sans frais</option></select></label>
            <button class="bouton" [class.principal]="!offres().length" [disabled]="occupe()">Voir mes prix</button>
          </div>
        </form>
        @if (offres().length) {
          <fieldset aria-live="polite">
            <legend>Choisissez votre formule</legend>
            <div class="offres">
              @for (o of offres(); track o.formule.code) {
                <label [class.choisi]="demande().formule === o.formule.code">
                  <input type="radio" name="offre" [checked]="demande().formule === o.formule.code" (change)="choisirFormule(o)" />
                  <span><strong>{{ o.formule.libelle }}</strong><b class="nombre">{{ o.tarif.montantEcheance | euros }}</b><small>{{ periodicite() }}, franchise {{ o.formule.franchise | euros }}</small>
                    <span class="petit">@for (g of o.formule.garanties; track g; let fin = $last) { {{ g | libelle }}{{ fin ? '' : ',' }} }</span></span>
                </label>
              }
            </div>
          </fieldset>
          <div class="rangee"><button type="button" class="bouton principal" [disabled]="occupe()" (click)="creer()">Créer mon devis</button><span class="doux petit">Sans engagement : rien n'est signé à cette étape.</span></div>
        }
      }
      @if (erreur()) { <p class="alerte" role="alert">{{ erreur() }}</p> }
    </section>
  `,
  styles: `
    .entre { justify-content: space-between; }
    .bascule { display: flex; border: 1px solid var(--trait); border-radius: 9px; overflow: hidden; }
    .bascule button { min-height: 44px; padding: 0 1.1rem; border: 0; background: var(--surface); font-weight: 600; cursor: pointer; }
    .bascule button[aria-pressed=true] { background: var(--sapin); color: #fff; }
    .bascule button:focus-visible { outline-offset: -3px; }
    .champs.serre { grid-template-columns: repeat(auto-fit, minmax(min(100%, 165px), 1fr)); }
    .bas { align-items: end; }
    details { font-size: .92rem; } details[open] { display: grid; gap: .8rem; }
    summary { cursor: pointer; color: var(--encre-2); padding: .4rem 0; } summary span { color: var(--sapin); text-decoration: underline; }
    details .champs { margin: .5rem 0 .8rem; } details .case { margin-top: .5rem; }
    .ng-submitted input.ng-invalid { border-color: var(--rouge); box-shadow: 0 0 0 1px var(--rouge); }
    fieldset { border: 0; padding: 0; margin: 0; min-width: 0; } legend { font: 650 1.05rem var(--titre); padding: 0 0 .7rem; }
    .offres { display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 230px), 1fr)); gap: .8rem; }
    .offres label { display: flex; gap: .7rem; padding: 1rem; border: 1px solid var(--trait); border-radius: 10px; cursor: pointer; }
    .offres label:hover { border-color: var(--sapin); }
    .offres label.choisi { border-color: var(--sapin); background: var(--sapin-pale); box-shadow: inset 0 0 0 1px var(--sapin); }
    .offres label > span { display: grid; align-content: start; }
    .offres b { font: 700 1.6rem/1.3 var(--titre); color: var(--sapin); } .offres small { color: var(--encre-2); margin-bottom: .4rem; }
  `,
})
export class Simulateur {
  private readonly api = inject(Api);
  readonly aujourdhui = isoJour();
  readonly demande = signal<DemandeTarif>(demandeVierge());
  readonly offres = signal<Offre[]>([]);
  readonly devis = signal<Devis | null>(null);
  readonly erreur = signal('');
  readonly invalide = signal(false);
  readonly occupe = signal(false);
  readonly periodicite = computed(() => ({ ANNUEL: 'par an', SEMESTRIEL: 'par semestre', TRIMESTRIEL: 'par trimestre', MENSUEL: 'par mois' })[this.demande().fractionnement]);
  private formules: Formule[] = [];

  choisir(produit: Produit): void {
    this.devis.set(null);
    this.modifier({ produit, formule: produit === 'AUTO' ? 'TIERS_PLUS' : 'CONFORT' });
  }
  /** Toute modification du dossier efface les prix affichés : ils ne seraient plus exacts. */
  modifier(m: Partial<DemandeTarif>): void {
    this.demande.update((d) => ({ ...d, ...m }));
    this.offres.set([]);
    this.erreur.set('');
    this.invalide.set(false);
  }
  auto(m: Partial<DemandeTarif['auto']>): void {
    this.modifier({ auto: { ...this.demande().auto!, ...m } });
  }
  habitation(m: Partial<DemandeTarif['habitation']>): void {
    this.modifier({ habitation: { ...this.demande().habitation!, ...m } });
  }
  choisirFormule(o: Offre): void {
    this.demande.update((d) => ({ ...d, formule: o.formule.code }));
  }
  recommencer(): void {
    this.devis.set(null);
    this.offres.set([]);
  }

  simuler(f: NgForm): Promise<void> | void {
    this.invalide.set(!!f.invalid);
    if (f.invalid) return;
    return this.executer(async () => {
      const demande = this.demande();
      if (!this.formules.length) this.formules = await this.api.lire<Formule[]>('souscriptions/formules');
      const offres = await Promise.all(this.formules.filter((x) => x.produit === demande.produit).map(async (formule) => ({
        formule, tarif: await this.api.envoyer<Tarif>('souscriptions/tarification', corpsDemande({ ...demande, formule: formule.code })),
      })));
      // Saisie modifiée pendant le calcul : ces prix ne correspondent plus
      if (demande === this.demande()) this.offres.set(offres);
    });
  }

  creer(): Promise<void> {
    return this.executer(async () => {
      this.devis.set(await this.api.envoyer<Devis>('devis', corpsDemande(this.demande())));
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
