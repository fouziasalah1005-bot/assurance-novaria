import { Component, computed, effect, inject, input, output, signal } from '@angular/core';
import { FormsModule, NgForm } from '@angular/forms';
import { ApiService, messageErreur } from '../../core/services/api.service';
import { EurosPipe, JourPipe, LibellePipe } from '../../shared/pipes/format';
import { Avenant, Contrat, DemandeTarif, Formule, ModificationContrat, Tarif } from '../../core/models/modeles';

/** Avenants d'un contrat : historique, et formulaire de modification pour l'assuré. */
@Component({
  selector: 'app-avenants',
  imports: [FormsModule, EurosPipe, JourPipe, LibellePipe],
  template: `
    @if (modifiable() || avenants().length) {
      <section class="panneau pile"><h2>{{ modifiable() ? 'Modifier le contrat' : 'Avenants' }}</h2>
        @if (succes(); as s) { <p class="alerte ok" role="status">{{ s }}</p> }
        @if (erreur()) { <p class="alerte" role="alert">{{ erreur() }}</p> }
        @if (modifiable()) {
          @if (modification(); as m) {
            <form #f="ngForm" class="pile" (ngSubmit)="calculer(f)" (input)="tarif.set(null)" (change)="tarif.set(null)" novalidate>
              <div class="champs">
                <label class="champ">Formule<select name="formule" [(ngModel)]="m.formule">@for (x of formulesProduit(); track x.code) { <option [value]="x.code">{{ x.libelle }}, franchise {{ x.franchise | euros }}</option> }</select></label>
                @if (contrat().produit === 'AUTO') {
                  <label class="champ">Véhicule<input name="vehicule" [(ngModel)]="m.vehicule" required maxlength="80" /></label>
                  <label class="champ">Puissance fiscale (CV)<input type="number" name="puissance" [(ngModel)]="m.puissanceFiscale" required min="1" max="60" /></label>
                  <label class="champ">Valeur du véhicule (€)<input type="number" name="valeur" [(ngModel)]="m.valeur" required min="500" max="150000" /></label>
                } @else {
                  <label class="champ">Type de logement<select name="type" [(ngModel)]="m.typeLogement"><option value="APPARTEMENT">Appartement</option><option value="MAISON">Maison</option></select></label>
                  <label class="champ">Surface (m²)<input type="number" name="surface" [(ngModel)]="m.surface" required min="9" max="1000" /></label>
                  <label class="champ">Valeur de vos biens (€)<input type="number" name="capital" [(ngModel)]="m.capitalMobilier" required min="1000" max="200000" /></label>
                }
                <label class="champ">Code postal<input name="cp" [(ngModel)]="m.codePostal" required pattern="[0-9]{5}" inputmode="numeric" maxlength="5" /></label>
              </div>
              @if (tarif(); as t) {
                <dl class="fiche">
                  <dt>Échéance</dt><dd>{{ contrat().montantEcheance | euros }} → {{ t.montantEcheance | euros }}, {{ (contrat().fractionnement | libelle).toLowerCase() }}</dd>
                  <dt>Prime annuelle</dt><dd>{{ contrat().primeTtc | euros }} → {{ t.primeTtc | euros }}</dd>
                  <dt>Franchise</dt><dd>{{ contrat().franchise | euros }} → {{ t.franchise | euros }}</dd>
                  <dt>Garanties</dt><dd>@for (g of t.garanties; track g; let fin = $last) { {{ g | libelle }}{{ fin ? '' : ',' }} }</dd>
                </dl>
                <p class="petit doux">Les nouvelles garanties commencent demain, ou au début du contrat s'il n'a pas commencé. Le nouveau prix s'applique à la prochaine quittance créée.</p>
              }
              <div class="rangee">
                @if (tarif()) { <button type="button" class="bouton principal" [disabled]="occupe()" (click)="valider()">Valider l'avenant</button> }
                @else { <button class="bouton principal" [disabled]="occupe()">Calculer le nouveau prix</button> }
                <button type="button" class="bouton" (click)="fermer()">Annuler</button>
              </div>
            </form>
          } @else {
            <p>Vous déménagez, vous changez de voiture ou de formule ? Votre contrat est mis à jour par un avenant, sans en signer un nouveau.</p>
            <div><button class="bouton" [disabled]="occupe()" (click)="ouvrir()">Modifier mon contrat</button></div>
          }
        }
        @for (a of avenants(); track a.numero) {
          <div class="avenant"><strong>{{ a.numero }}</strong>, effet le {{ a.dateEffet | jour }}
            @if (a.ancienneFormule !== a.nouvelleFormule) { <span>Formule : {{ a.ancienneFormule }} → {{ a.nouvelleFormule }}</span> }
            @if (a.ancienObjet !== a.nouvelObjet) { <span>Objet assuré : {{ a.ancienObjet }} → {{ a.nouvelObjet }}</span> }
            <span>Échéance : {{ a.ancienneEcheance | euros }} → {{ a.nouvelleEcheance | euros }}</span>
          </div>
        }
      </section>
    }
  `,
  styles: `.avenant { border-top: 1px solid var(--trait, #ddd); padding-top: .8rem; } .avenant span { display: block; }`,
})
export class Avenants {
  private readonly api = inject(ApiService);
  readonly contrat = input.required<Contrat>();
  readonly assure = input(false);
  /** Le contrat a changé : la page le relit. */
  readonly modifie = output<void>();

  readonly avenants = signal<Avenant[]>([]);
  readonly modification = signal<ModificationContrat | null>(null);
  readonly tarif = signal<Tarif | null>(null);
  readonly erreur = signal('');
  readonly succes = signal('');
  readonly occupe = signal(false);
  private readonly formules = signal<Formule[]>([]);
  readonly formulesProduit = computed(() => this.formules().filter((f) => f.produit === this.contrat().produit));
  readonly modifiable = computed(() => this.assure() && this.contrat().modificationPossible);
  private readonly id = computed(() => this.contrat().id);

  constructor() {
    effect(() => void this.lister(this.id()));
  }

  private async lister(id: string): Promise<void> {
    try {
      this.avenants.set(await this.api.lire<Avenant[]>(`contrats/${id}/avenants`));
    } catch (e) {
      this.erreur.set(messageErreur(e));
    }
  }

  /** Formulaire prérempli avec les déclarations actuelles. */
  ouvrir(): Promise<void> {
    return this.executer(async () => {
      const [formules, actuelle] = await Promise.all([
        this.api.lire<Formule[]>('souscriptions/formules'),
        this.api.lire<DemandeTarif>(`souscriptions/contrats/${this.id()}/declarations`),
      ]);
      this.formules.set(formules);
      const { formule, auto: a, habitation: h } = actuelle;
      this.modification.set(a
        ? { formule, codePostal: a.codePostal, vehicule: a.vehicule, puissanceFiscale: a.puissanceFiscale, valeur: a.valeur }
        : { formule, codePostal: h!.codePostal, typeLogement: h!.typeLogement, surface: h!.surface, capitalMobilier: h!.capitalMobilier });
    });
  }

  calculer(formulaire: NgForm): Promise<void> {
    formulaire.control.markAllAsTouched();
    if (formulaire.invalid) {
      this.erreur.set('Complétez ou corrigez les champs signalés en rouge.');
      return Promise.resolve();
    }
    return this.executer(async () => {
      this.tarif.set(await this.api.envoyer<Tarif>(`souscriptions/contrats/${this.id()}/avenants/simulations`, this.modification()));
    });
  }

  valider(): Promise<void> {
    return this.executer(async () => {
      const cree = await this.api.envoyer<{ numero: string }>(`souscriptions/contrats/${this.id()}/avenants`, this.modification());
      this.fermer();
      this.succes.set(`Avenant ${cree.numero} enregistré.`);
      this.modifie.emit();
      await this.lister(this.id());
    });
  }

  fermer(): void {
    this.modification.set(null);
    this.tarif.set(null);
    this.erreur.set('');
  }

  private async executer(action: () => Promise<void>): Promise<void> {
    this.occupe.set(true);
    this.erreur.set('');
    this.succes.set('');
    try {
      await action();
    } catch (e) {
      this.erreur.set(messageErreur(e));
    } finally {
      this.occupe.set(false);
    }
  }
}
