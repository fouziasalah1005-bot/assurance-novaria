import { Component, computed, inject, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { ApiService, messageErreur } from '../../core/services/api.service';
import { isoJour } from '../../shared/pipes/format';
import { Contrat, Page, SinistreDetail, TypeSinistre } from '../../core/models/modeles';

@Component({
  selector: 'app-declaration',
  imports: [FormsModule, RouterLink],
  template: `
    <div class="page etroite">
      <div class="entete"><div><h1>Déclarer un sinistre</h1><p>Un gestionnaire étudie votre dossier dès l'envoi. Vous suivez chaque étape en ligne.</p></div></div>
      @if (contrats(); as liste) {
        @if (!liste.length) { <div class="panneau vide">Il faut un contrat signé pour déclarer un sinistre. <a class="bouton principal" routerLink="/souscription">Faire un devis</a></div> }
        @else {
          <form class="panneau pile" (ngSubmit)="envoyer()">
            <label class="champ">Contrat concerné<select name="contrat" [ngModel]="contratId()" (ngModelChange)="choisir($event)">
              @for (c of liste; track c.id) { <option [value]="c.id">{{ c.objetAssure }} ({{ c.numero }})</option> }</select></label>
            <fieldset><legend>Que s'est-il passé ?</legend>
              <div class="types">@for (t of typesPossibles(); track t.code) {
                <label [class.choisi]="type() === t.code"><input type="radio" name="type" [value]="t.code" [ngModel]="type()" (ngModelChange)="type.set($event)" />{{ t.libelle }}</label> }</div>
              @if (typeChoisi(); as t) { <p class="petit doux">À déclarer sous {{ t.delaiJoursOuvres }} jours ouvrés. Passé ce délai, déclarez quand même : votre situation sera étudiée.</p> }
            </fieldset>
            <div class="champs">
              <label class="champ">Date du sinistre<input type="date" name="date" [(ngModel)]="date" [max]="aujourdhui" required /></label>
              <label class="champ">Lieu<input name="lieu" [(ngModel)]="lieu" maxlength="150" required placeholder="Rue et ville" /></label>
              <label class="champ">Estimation des dommages (€)<input type="number" name="montant" [(ngModel)]="montant" min="0" max="1000000" required /></label>
              <label class="champ large">Description des faits<textarea name="description" [(ngModel)]="description" maxlength="2000" required placeholder="Circonstances, dommages constatés, tiers impliqués"></textarea>
                <small>20 caractères minimum ({{ description.length }})</small></label>
            </div>
            @if (erreur()) { <p class="alerte" role="alert">{{ erreur() }}</p> }
            <div class="rangee"><button class="bouton principal" [disabled]="occupe() || !complet()">Envoyer ma déclaration</button><a class="bouton" routerLink="/sinistres">Annuler</a></div>
          </form>
        }
      } @else if (erreur()) { <p class="alerte" role="alert">{{ erreur() }}</p> }
    </div>
  `,
  styles: `
    .etroite { max-width: 820px; }
    fieldset { border: 0; padding: 0; margin: 0; display: grid; gap: .6rem; }
    legend { font-weight: 600; font-size: .92rem; margin-bottom: .5rem; padding: 0; }
    .types { display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 190px), 1fr)); gap: .6rem; }
    .types label { display: flex; gap: .6rem; padding: .75rem .9rem; border: 1px solid var(--trait); border-radius: 9px; cursor: pointer; }
    .types label.choisi { border-color: var(--sapin); background: var(--sapin-pale); }
  `,
})
export class Declaration {
  private readonly api = inject(ApiService);
  private readonly router = inject(Router);
  readonly exemple = input<string>();
  readonly aujourdhui = isoJour();
  readonly contrats = signal<Contrat[] | null>(null);
  private readonly types = signal<TypeSinistre[]>([]);
  readonly contratId = signal('');
  readonly type = signal('');
  readonly erreur = signal('');
  readonly occupe = signal(false);
  readonly typesPossibles = computed(() => {
    const produit = this.contrats()?.find((c) => c.id === this.contratId())?.produit;
    return this.types().filter((t) => t.produit === produit);
  });
  readonly typeChoisi = computed(() => this.types().find((t) => t.code === this.type()));
  date = isoJour();
  lieu = '';
  description = '';
  montant: number | null = null;

  constructor() {
    void this.charger();
  }

  choisir(id: string): void {
    this.contratId.set(id);
    this.type.set(this.typesPossibles()[0]?.code ?? '');
  }

  complet(): boolean {
    return !!this.type() && !!this.date && !!this.lieu.trim() && this.description.trim().length >= 20 && this.montant != null;
  }

  async envoyer(): Promise<void> {
    this.occupe.set(true);
    this.erreur.set('');
    try {
      const s = await this.api.envoyer<SinistreDetail>('sinistres', {
        contratId: this.contratId(), type: this.type(), dateSurvenance: this.date, lieu: this.lieu, description: this.description, montantEstime: this.montant,
      });
      await this.router.navigate(['/sinistres', s.resume.id]);
    } catch (e) {
      this.erreur.set(messageErreur(e));
    } finally {
      this.occupe.set(false);
    }
  }

  private async charger(): Promise<void> {
    try {
      const [contrats, types] = await Promise.all([
        this.api.lire<Page<Contrat>>('contrats', { taille: 100 }), this.api.lire<TypeSinistre[]>('sinistres/types'),
      ]);
      this.types.set(types);
      this.contrats.set(contrats.content.filter((c) => c.statut !== 'EN_ATTENTE_SIGNATURE'));
      const exemple = this.exemple() === 'degat-des-eaux';
      // Par défaut, un contrat qui couvre déjà l'assuré aujourd'hui
      const actifs = this.contrats()!.filter((c) => c.statut === 'ACTIF' && c.dateEffet <= this.aujourdhui);
      const premier = actifs.find((c) => exemple && c.produit === 'HABITATION') ?? actifs[0] ?? this.contrats()![0];
      if (premier) this.choisir(premier.id);
      if (exemple && premier?.produit === 'HABITATION') {
        this.type.set('DEGAT_DES_EAUX');
        this.lieu = 'Rue Paul Bert, Lyon';
        this.description = "Fuite du lave-linge pendant la nuit : parquet du salon gondolé et bas de mur humide.";
        this.montant = 1200;
      }
    } catch (e) {
      this.erreur.set(messageErreur(e));
    }
  }
}
