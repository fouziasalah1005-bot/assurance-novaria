import { Component, ElementRef, computed, inject, signal } from '@angular/core';
import { FormsModule, NgForm } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { ApiService, messageErreur } from '../../core/services/api.service';
import { AuthService } from '../../core/services/auth.service';
import { corpsDemande, demandeVierge, risquesExemple } from './exemples';
import { EurosPipe, JourPipe, LibellePipe, isoJour } from '../../shared/pipes/format';
import { DemandeTarif, Devis, Formule, Produit, Tarif } from '../../core/models/modeles';
import { RETOUR_SIMULATION, garderSimulation, reprendreSimulation } from '../../core/storage/simulation.storage';
import { Champ, erreurDe } from '../../shared/components/champ';

interface Offre { formule: Formule; tarif: Tarif }

/** Simulation rapide, ouverte aux visiteurs : comparer les formules, puis enregistrer un devis une fois connecté. */
@Component({
  selector: 'app-simulateur',
  imports: [Champ, FormsModule, RouterLink, EurosPipe, JourPipe, LibellePipe],
  template: `
    <section class="panneau pile" aria-labelledby="t-simulation">
      <div class="rangee entre">
        <h2 id="t-simulation" tabindex="-1">{{ offres().length ? 'Choisissez votre formule' : devis() ? 'Votre devis est enregistré' : 'Simuler un devis' }}</h2>
        @if (offres().length) { <button type="button" class="lien" (click)="offres.set([])">Modifier ma saisie</button> }
        @else if (!devis()) { <button type="button" class="lien" (click)="remplirExemple()">Remplir un exemple</button> }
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
      } @else if (offres().length) {
        <fieldset>
          <legend class="masque">Formule</legend>
          <div class="offres">
            @for (o of offres(); track o.formule.code) {
              <label [class.choisi]="demande().formule === o.formule.code">
                <input type="radio" name="offre" [disabled]="occupe()" [checked]="demande().formule === o.formule.code" (change)="choisirFormule(o)" />
                <span><strong>{{ o.formule.libelle }}</strong>
                  <span class="petit">@for (g of o.formule.garanties; track g; let fin = $last) { {{ g | libelle }}{{ fin ? '' : ',' }} }</span>
                  <small>Franchise {{ o.formule.franchise | euros }}</small></span>
                <span class="prix"><b class="nombre">{{ o.tarif.montantEcheance | euros }}</b><small>{{ periodicite() }}</small></span>
              </label>
            }
          </div>
        </fieldset>
        <label class="rythme">Paiement<select name="rythme" [disabled]="occupe()" [ngModel]="demande().fractionnement" (ngModelChange)="changerRythme($event)">
          <option value="MENSUEL">Mensuel (+5 %)</option><option value="TRIMESTRIEL">Trimestriel (+3 %)</option><option value="SEMESTRIEL">Semestriel (+2 %)</option><option value="ANNUEL">Annuel, sans frais</option></select></label>
        <div class="rangee actions">
          @if (auth.connecte()) {
            <button type="button" class="bouton principal" [disabled]="occupe()" (click)="creer()">Créer mon devis</button>
          } @else {
            <button type="button" class="bouton principal" (click)="garder('inscription')">Créer un compte et garder ce devis</button>
            <button type="button" class="lien" (click)="garder('connexion')">J'ai déjà un compte</button>
          }
        </div>
        <p class="doux petit">Sans engagement : rien n'est signé à cette étape. Votre devis reste valable 30 jours.</p>
      } @else {
        <div class="bascule" role="group" aria-label="Que souhaitez-vous assurer ?">
          <button type="button" [attr.aria-pressed]="demande().produit === 'AUTO'" (click)="choisir('AUTO')">Une voiture</button>
          <button type="button" [attr.aria-pressed]="demande().produit === 'HABITATION'" (click)="choisir('HABITATION')">Un logement</button>
        </div>
        <!-- Un formulaire neuf par produit : les erreurs de l'un ne s'affichent pas sur l'autre -->
        @for (produit of [demande().produit]; track produit) {
        <form #f="ngForm" class="pile" (ngSubmit)="simuler(f)" novalidate>
          @if (demande().produit === 'AUTO') {
            @let a = demande().auto!;
            <div class="champs serre">
              <app-champ libelle="Véhicule" [erreur]="erreurDe(f, vehicule)"><input #vehicule="ngModel" name="vehicule" [ngModel]="a.vehicule" (ngModelChange)="auto({ vehicule: $event })" required maxlength="80" placeholder="Marque et modèle" /></app-champ>
              <app-champ libelle="Valeur estimée (€)" [erreur]="erreurDe(f, valeur)"><input #valeur="ngModel" type="number" inputmode="numeric" name="valeur" [ngModel]="a.valeur" (ngModelChange)="auto({ valeur: $event })" required min="500" max="150000" placeholder="16000" /></app-champ>
              <app-champ libelle="Date de naissance" [erreur]="erreurDe(f, naissance)"><input #naissance="ngModel" type="date" name="naissance" [ngModel]="a.dateNaissance" (ngModelChange)="auto({ dateNaissance: $event })" required [max]="aujourdhui" autocomplete="bday" /></app-champ>
              <app-champ libelle="Date du permis" [erreur]="erreurDe(f, permis)"><input #permis="ngModel" type="date" name="permis" [ngModel]="a.datePermis" (ngModelChange)="auto({ datePermis: $event })" required [max]="aujourdhui" /></app-champ>
              <app-champ libelle="Code postal" [erreur]="erreurDe(f, cpAuto)"><input #cpAuto="ngModel" name="cpAuto" [ngModel]="a.codePostal" (ngModelChange)="auto({ codePostal: $event })" required pattern="[0-9]{5}" inputmode="numeric" maxlength="5" autocomplete="postal-code" placeholder="69003" /></app-champ>
              <app-champ libelle="Bonus-malus" [erreur]="erreurDe(f, crm)"><input #crm="ngModel" type="number" inputmode="decimal" name="crm" [ngModel]="a.bonusMalus" (ngModelChange)="auto({ bonusMalus: $event })" required min="0.5" max="3.5" step="0.01" /></app-champ>
            </div>
            <details [open]="f.submitted && (puissance.invalid || accidents.invalid)">
              <summary>{{ a.puissanceFiscale }} CV, {{ a.sinistresResponsables || 'aucun' }} accident responsable, {{ a.resiliePourNonPaiement ? 'déjà résilié' : 'jamais résilié' }} pour non-paiement. <span>Modifier</span></summary>
              <div class="champs serre">
              <app-champ libelle="Puissance fiscale (CV)" [erreur]="erreurDe(f, puissance)"><input #puissance="ngModel" type="number" inputmode="numeric" name="puissance" [ngModel]="a.puissanceFiscale" (ngModelChange)="auto({ puissanceFiscale: $event })" required min="1" max="60" /></app-champ>
              <app-champ libelle="Accidents responsables sur 3 ans" [erreur]="erreurDe(f, accidents)"><input #accidents="ngModel" type="number" inputmode="numeric" name="accidents" [ngModel]="a.sinistresResponsables" (ngModelChange)="auto({ sinistresResponsables: $event })" required min="0" max="20" /></app-champ>
              </div>
              <label class="case"><input type="checkbox" name="npAuto" [ngModel]="a.resiliePourNonPaiement" (ngModelChange)="auto({ resiliePourNonPaiement: $event })" />Un assureur a résilié mon contrat pour non-paiement dans les 24 derniers mois</label>
            </details>
          } @else {
            @let h = demande().habitation!;
            <div class="champs serre">
              <app-champ libelle="Logement"><select name="type" [ngModel]="h.typeLogement" (ngModelChange)="habitation({ typeLogement: $event })"><option value="APPARTEMENT">Appartement</option><option value="MAISON">Maison</option></select></app-champ>
              <app-champ libelle="Vous êtes"><select name="occupation" [ngModel]="h.occupation" (ngModelChange)="habitation({ occupation: $event })"><option value="LOCATAIRE">Locataire</option><option value="PROPRIETAIRE">Propriétaire occupant</option></select></app-champ>
              <app-champ libelle="Surface (m²)" [erreur]="erreurDe(f, surface)"><input #surface="ngModel" type="number" inputmode="numeric" name="surface" [ngModel]="h.surface" (ngModelChange)="habitation({ surface: $event })" required min="9" max="1000" placeholder="45" /></app-champ>
              <app-champ libelle="Code postal" [erreur]="erreurDe(f, cpHab)"><input #cpHab="ngModel" name="cpHab" [ngModel]="h.codePostal" (ngModelChange)="habitation({ codePostal: $event })" required pattern="[0-9]{5}" inputmode="numeric" maxlength="5" autocomplete="postal-code" placeholder="69003" /></app-champ>
              <app-champ libelle="Valeur de vos biens (€)" aide="Meubles, appareils, vêtements" [erreur]="erreurDe(f, capital)"><input #capital="ngModel" type="number" inputmode="numeric" name="capital" [ngModel]="h.capitalMobilier" (ngModelChange)="habitation({ capitalMobilier: $event })" required min="1000" max="200000" placeholder="12000" /></app-champ>
            </div>
            <details [open]="f.submitted && sinistres.invalid">
              <summary>{{ h.sinistres || 'Aucun' }} sinistre sur 3 ans, {{ h.alarme ? 'avec' : 'sans' }} alarme, {{ h.resiliePourNonPaiement ? 'déjà résilié' : 'jamais résilié' }} pour non-paiement. <span>Modifier</span></summary>
              <div class="champs serre">
              <app-champ libelle="Sinistres sur 3 ans" [erreur]="erreurDe(f, sinistres)"><input #sinistres="ngModel" type="number" inputmode="numeric" name="sinistres" [ngModel]="h.sinistres" (ngModelChange)="habitation({ sinistres: $event })" required min="0" max="20" /></app-champ>
              </div>
              <label class="case"><input type="checkbox" name="alarme" [ngModel]="h.alarme" (ngModelChange)="habitation({ alarme: $event })" />Le logement est équipé d'une alarme</label>
              <label class="case"><input type="checkbox" name="npHab" [ngModel]="h.resiliePourNonPaiement" (ngModelChange)="habitation({ resiliePourNonPaiement: $event })" />Un assureur a résilié mon contrat pour non-paiement dans les 24 derniers mois</label>
            </details>
          }
          <button class="bouton principal envoi" [disabled]="occupe()">{{ occupe() ? 'Calcul en cours…' : 'Voir mes prix' }}</button>
        </form>
        }
      }
      @if (erreur()) { <p class="alerte" role="alert">{{ erreur() }}</p> }
    </section>
  `,
  styles: `
    .panneau { gap: .7rem; padding: 1.1rem 1.2rem; } h2 { font-size: 1.15rem; }
    .entre { justify-content: space-between; flex-wrap: nowrap; } .lien { flex: none; } h2:focus { outline: none; }
    .lien { min-height: 32px; border: 0; padding: 0; background: none; color: var(--sapin); font-size: .92rem; font-weight: 600; text-decoration: underline; cursor: pointer; }
    .bascule { display: grid; grid-template-columns: 1fr 1fr; border: 1px solid var(--sapin); border-radius: 9px; overflow: hidden; }
    .bascule button { min-height: 44px; border: 0; background: var(--surface); color: var(--sapin); font-weight: 600; cursor: pointer; }
    .bascule button[aria-pressed=true] { background: var(--sapin); color: #fff; }
    .bascule button:focus-visible { outline-offset: -3px; }
    form { gap: .65rem; }
    .champs.serre { grid-template-columns: repeat(auto-fit, minmax(min(100%, 150px), 1fr)); gap: .55rem .8rem; }
    /* Compact à la souris ; sur écran tactile, les cibles gardent 44 px */
    @media (pointer: fine) { .panneau input:not([type=checkbox], [type=radio]), .panneau select { min-height: 38px; padding-block: .35rem; } .bascule button { min-height: 38px; } }
    @media (max-width: 560px) { .panneau { padding: 1.1rem; } .champs.serre { grid-template-columns: repeat(2, minmax(0, 1fr)); gap: .65rem .75rem; align-items: end; } }
    details { font-size: .84rem; }
    summary { cursor: pointer; color: var(--encre-2); padding: .2rem 0; } summary span { color: var(--sapin); text-decoration: underline; }
    details .champs { margin: .5rem 0 .6rem; } details .case { margin-top: .4rem; }
    .ng-submitted input.ng-invalid { border-color: var(--rouge); box-shadow: 0 0 0 1px var(--rouge); }
    .envoi { min-height: 44px; }
    fieldset { border: 0; padding: 0; margin: 0; min-width: 0; }
    .masque { position: absolute; width: 1px; height: 1px; overflow: hidden; clip-path: inset(50%); }
    .offres { display: grid; gap: .45rem; } .offres .petit { font-size: .82rem; }
    .offres label { display: grid; grid-template-columns: auto 1fr auto; gap: .65rem; padding: .55rem .8rem; border: 1px solid var(--trait); border-radius: 10px; cursor: pointer; }
    .offres label:hover { border-color: var(--sapin); }
    .offres label:focus-within { outline: 3px solid var(--safran); outline-offset: 2px; } .offres input:focus-visible { outline: none; }
    .offres label.choisi { border-color: var(--sapin); background: var(--sapin-pale); box-shadow: inset 0 0 0 1px var(--sapin); }
    .offres label > span { display: grid; align-content: start; line-height: 1.4; } .offres small { color: var(--encre-2); } .offres input { margin-left: 0; }
    .offres .prix { text-align: right; } .offres b { font: 700 1.25rem/1.2 var(--titre); color: var(--sapin); white-space: nowrap; }
    @media (max-width: 560px) { .offres label { gap: .1rem .7rem; } .offres label > span:not(.prix) { display: contents; } .offres .prix { grid-area: 1 / 3; } .offres strong { grid-area: 1 / 2; } .offres .petit { grid-area: 2 / 2 / 3 / 4; } .offres label > span:not(.prix) small { grid-area: 3 / 2 / 4 / 4; } }
    .rythme { display: flex; align-items: center; gap: .8rem; font-weight: 600; font-size: .92rem; } .rythme select { width: auto; }
    .actions .bouton { flex: 1 1 auto; }
  `,
})
export class Simulateur {
  private readonly api = inject(ApiService);
  private readonly route = inject(ActivatedRoute);
  private readonly routeur = inject(Router);
  readonly auth = inject(AuthService);
  private readonly hote = inject<ElementRef<HTMLElement>>(ElementRef);
  readonly erreurDe = erreurDe;
  readonly aujourdhui = isoJour();
  readonly demande = signal<DemandeTarif>(demandeVierge());
  readonly offres = signal<Offre[]>([]);
  readonly devis = signal<Devis | null>(null);
  readonly erreur = signal('');
  readonly occupe = signal(false);
  readonly periodicite = computed(() => ({ ANNUEL: 'par an', SEMESTRIEL: 'par semestre', TRIMESTRIEL: 'par trimestre', MENSUEL: 'par mois' })[this.demande().fractionnement]);
  private formules: Formule[] = [];

  constructor() {
    if (this.auth.connecte() && this.route.snapshot.queryParamMap.get('simulation') === 'reprise') void this.reprendre();
  }

  choisir(produit: Produit): void {
    this.devis.set(null);
    this.modifier({ produit, formule: produit === 'AUTO' ? 'TIERS_PLUS' : 'CONFORT' });
  }
  /** Toute modification du dossier efface les prix affichés : ils ne seraient plus exacts. */
  modifier(m: Partial<DemandeTarif>): void {
    this.demande.update((d) => ({ ...d, ...m }));
    this.offres.set([]);
    this.erreur.set('');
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
  /** Le rythme change le prix, pas le dossier : les formules restent affichées et sont recalculées. */
  async changerRythme(fractionnement: DemandeTarif['fractionnement']): Promise<void> {
    this.demande.update((d) => ({ ...d, fractionnement }));
    await this.executer(() => this.calculer());
    // Sans réponse, les anciens prix ne correspondent plus au rythme choisi
    if (this.erreur()) this.offres.set([]);
  }
  remplirExemple(): void {
    this.modifier(risquesExemple());
  }
  recommencer(): void {
    this.devis.set(null);
    this.offres.set([]);
  }

  async simuler(f: NgForm): Promise<void> {
    if (f.invalid) {
      this.focaliser('input.ng-invalid');
      return;
    }
    await this.executer(() => this.calculer());
    if (this.offres().length) this.focaliser('h2');
  }

  private async calculer(): Promise<void> {
    const demande = this.demande();
    if (!this.formules.length) this.formules = await this.api.lire<Formule[]>('souscriptions/formules');
    const offres = await Promise.all(this.formules.filter((x) => x.produit === demande.produit).map(async (formule) => ({
      formule, tarif: await this.api.envoyer<Tarif>('souscriptions/tarifications', corpsDemande({ ...demande, formule: formule.code })),
    })));
    // Saisie modifiée pendant le calcul : ces prix ne correspondent plus
    if (demande === this.demande()) this.offres.set(offres);
  }

  /** Amène le clavier et le lecteur d'écran au bon endroit, une fois l'affichage à jour. */
  private focaliser(selecteur: string): void {
    setTimeout(() => this.hote.nativeElement.querySelector<HTMLElement>(selecteur)?.focus());
  }

  creer(): Promise<void> {
    return this.executer(async () => {
      this.devis.set(await this.api.envoyer<Devis>('devis', corpsDemande(this.demande())));
      this.offres.set([]);
    });
  }

  /** Visiteur : la saisie est gardée le temps de l'inscription ou de la connexion. */
  garder(moyen: 'inscription' | 'connexion'): void {
    garderSimulation(this.demande());
    if (moyen === 'inscription') this.auth.inscrire(RETOUR_SIMULATION);
    else this.auth.connecter(undefined, RETOUR_SIMULATION);
  }

  /** Retour de Keycloak : le devis choisi avant la connexion est enregistré, sans nouvelle saisie. */
  private async reprendre(): Promise<void> {
    const demande = reprendreSimulation();
    if (demande) {
      this.demande.set(demande);
      await this.creer();
    }
    void this.routeur.navigate([], { queryParams: {}, replaceUrl: true });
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
