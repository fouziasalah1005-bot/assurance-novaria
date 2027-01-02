import { Component, computed, effect, inject, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ApiService, messageErreur } from '../../core/services/api.service';
import { EurosPipe, JourPipe } from '../../shared/pipes/format';
import { DossierDetail, StatutDossier } from '../../core/models/modeles';
import { STATUTS, Statut } from '../../shared/components/statut';

const ACTIONS: Record<StatutDossier, string> = {
  DECLARE: '', EN_INSTRUCTION: 'Prendre en charge', EXPERTISE: 'Demander une expertise', ACCEPTE: 'Accepter', REFUSE: 'Refuser', INDEMNISE: "Verser l'indemnité",
};

@Component({
  selector: 'app-dossier',
  imports: [FormsModule, RouterLink, Statut, EurosPipe, JourPipe],
  template: `
    <div class="page">
      <a routerLink="/">Retour aux dossiers</a>
      @if (dossier(); as d) {
        <div class="entete"><div><h1>{{ d.resume.type }}</h1><p>{{ d.resume.numero }}, {{ d.resume.nomAssure }}, contrat {{ d.resume.numeroContrat }}</p></div><app-statut [code]="d.resume.statut" /></div>
        <p class="alerte" [class.ok]="d.resume.garantieAcquise && !d.resume.horsDelai" [class.attention]="d.resume.garantieAcquise && d.resume.horsDelai"><strong>Analyse de Novaria.</strong> {{ d.analyse }}</p>
        <div class="deux">
          <div class="pile">
            <section class="panneau pile"><h2>Déclaration</h2><p>{{ d.description }}</p>
              <dl class="fiche"><dt>Survenu le</dt><dd>{{ d.resume.dateSurvenance | jour }}</dd><dt>Déclaré le</dt><dd>{{ d.resume.declareLe | jour }}</dd><dt>Lieu</dt><dd>{{ d.lieu }}</dd><dt>Estimation</dt><dd>{{ d.resume.montantEstime | euros }}</dd></dl></section>
            @if (d.montantExpertise !== null) {
              <section class="panneau pile"><h2>Calcul de l'indemnité</h2>
                <dl class="fiche"><dt>Dommages retenus</dt><dd>{{ d.montantExpertise | euros }}</dd><dt>Vétusté</dt><dd>{{ d.vetuste }} %</dd><dt>Franchise</dt><dd>{{ d.franchise | euros }}</dd><dt>Indemnité</dt><dd class="total">{{ d.resume.montantIndemnise | euros }}</dd></dl></section>
            }
          </div>
          <div class="pile">
            @if (d.suivants.length) {
              <section class="panneau pile"><h2>Décision</h2>
                <div class="rangee">@for (s of suivants(); track s) { <button class="bouton compact" [class.principal]="cible() === s" [attr.aria-pressed]="cible() === s" (click)="cible.set(s)">{{ actions[s] }}</button> }</div>
                @if (cible(); as c) {
                  @if (c === 'ACCEPTE') { <div class="champs">
                    <label class="champ">Dommages retenus (€)<input type="number" min="0" [ngModel]="montant()" (ngModelChange)="montant.set($event)" /></label>
                    <label class="champ">Vétusté (%)<input type="number" min="0" max="100" [ngModel]="vetuste()" (ngModelChange)="vetuste.set($event)" /></label></div>
                    <p class="petit">Indemnité estimée : <strong>{{ estimation() | euros }}</strong> après vétusté et franchise de {{ d.franchise | euros }}.</p> }
                  <label class="champ">Message à l'assuré{{ c === 'REFUSE' ? ' (motif obligatoire)' : '' }}<textarea [(ngModel)]="commentaire" maxlength="1000"></textarea></label>
                  <div><button class="bouton principal" [disabled]="occupe()" (click)="decider(c)">{{ actions[c] }}</button></div>
                }
              </section>
            }
            @if (erreur()) { <p class="alerte" role="alert">{{ erreur() }}</p> }
            <section class="panneau pile"><h2>Suivi du dossier</h2>
              <ol class="suivi">@for (e of d.etapes; track $index) { <li><strong>{{ libelle(e.statut) }}</strong><small>{{ e.date | jour: true }}, {{ e.auteur }}</small>@if (e.commentaire) { <p>{{ e.commentaire }}</p> }</li> }</ol></section>
          </div>
        </div>
      } @else if (erreur()) { <p class="alerte" role="alert">{{ erreur() }}</p> }
    </div>
  `,
  styles: `
    .total { font: 700 1.3rem var(--titre); color: var(--marque); }
    .suivi { list-style: none; margin: 0; padding: 0; }
    .suivi li { position: relative; padding: 0 0 1.2rem 1.6rem; border-left: 2px solid var(--trait); margin-left: .4rem; }
    .suivi li:last-child { border-color: transparent; padding-bottom: 0; }
    .suivi li::before { content: ''; position: absolute; left: -7px; top: .35rem; width: 12px; height: 12px; border-radius: 50%; background: var(--marque); }
    .suivi small { display: block; color: var(--encre-2); }
  `,
})
export class FicheDossier {
  private readonly api = inject(ApiService);
  readonly id = input.required<string>();
  readonly actions = ACTIONS;
  readonly dossier = signal<DossierDetail | null>(null);
  readonly erreur = signal('');
  readonly occupe = signal(false);
  readonly cible = signal<StatutDossier | ''>('');
  readonly montant = signal<number | null>(null);
  readonly vetuste = signal<number | null>(0);
  readonly suivants = computed(() => (Object.keys(ACTIONS) as StatutDossier[]).filter((a) => this.dossier()?.suivants.includes(a)));
  readonly estimation = computed(() => Math.max(0, ((this.montant() ?? 0) * (100 - (this.vetuste() ?? 0))) / 100 - (this.dossier()?.franchise ?? 0)));
  commentaire = '';

  constructor() {
    effect(() => {
      this.api.lire<DossierDetail>(`dossiers/${this.id()}`).then((d) => this.afficher(d), (e) => this.erreur.set(messageErreur(e)));
    });
  }

  libelle(statut: StatutDossier): string {
    return statut === 'DECLARE' ? 'Déclaré' : STATUTS[statut][0];
  }

  async decider(statut: StatutDossier): Promise<void> {
    this.occupe.set(true);
    this.erreur.set('');
    const chiffrage = statut === 'ACCEPTE' ? { montantExpertise: this.montant(), vetuste: this.vetuste() } : {};
    try {
      this.afficher(await this.api.envoyer<DossierDetail>(`dossiers/${this.id()}/decisions`, { statut, commentaire: this.commentaire, ...chiffrage }));
    } catch (e) {
      this.erreur.set(messageErreur(e));
    } finally {
      this.occupe.set(false);
    }
  }

  private afficher(d: DossierDetail): void {
    this.dossier.set(d);
    this.montant.set(d.resume.montantEstime);
    this.commentaire = '';
    this.cible.set(d.suivants.length === 1 ? d.suivants[0] : '');
  }
}
