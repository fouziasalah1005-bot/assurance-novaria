import { Component, effect, inject, input, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ApiService, messageErreur } from '../../core/services/api.service';
import { EurosPipe, JourPipe } from '../../shared/pipes/format';
import { SinistreDetail } from '../../core/models/modeles';
import { STATUTS, Statut } from '../../shared/components/statut';

@Component({
  selector: 'app-sinistre',
  imports: [RouterLink, Statut, EurosPipe, JourPipe],
  template: `
    <div class="page">
      <a routerLink="/sinistres">Retour aux sinistres</a>
      @if (dossier(); as d) {
        <div class="entete"><div><h1>{{ d.resume.type }}</h1><p>{{ d.resume.numero }}, {{ d.resume.nomAssure }}, contrat <a [routerLink]="['/contrats', d.contratId]">{{ d.resume.numeroContrat }}</a></p></div><app-statut [code]="d.resume.statut" /></div>
        <p class="alerte" [class.ok]="d.resume.garantieAcquise && !d.resume.horsDelai" [class.attention]="d.resume.garantieAcquise && d.resume.horsDelai"><strong>Analyse automatique.</strong> {{ d.analyse }}</p>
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
            <section class="panneau pile"><h2>Suivi du dossier</h2><p class="petit doux">Le dossier est étudié par le service sinistres. Chaque réponse apparaît ici.</p>
              <ol class="suivi">@for (e of d.etapes; track $index) { <li><strong>{{ libelle(e.statut) }}</strong><small>{{ e.date | jour: true }}, {{ e.auteur }}</small>@if (e.commentaire) { <p>{{ e.commentaire }}</p> }</li> }</ol></section>
          </div>
        </div>
      } @else if (erreur()) { <p class="alerte" role="alert">{{ erreur() }}</p> }
    </div>
  `,
  styles: `
    .total { font: 700 1.3rem var(--titre); color: var(--sapin); }
    .suivi { list-style: none; margin: 0; padding: 0; }
    .suivi li { position: relative; padding: 0 0 1.2rem 1.6rem; border-left: 2px solid var(--trait); margin-left: .4rem; }
    .suivi li:last-child { border-color: transparent; padding-bottom: 0; }
    .suivi li::before { content: ''; position: absolute; left: -7px; top: .35rem; width: 12px; height: 12px; border-radius: 50%; background: var(--sapin); }
    .suivi small { display: block; color: var(--encre-2); }
  `,
})
export class FicheSinistre {
  private readonly api = inject(ApiService);
  readonly id = input.required<string>();
  readonly dossier = signal<SinistreDetail | null>(null);
  readonly erreur = signal('');

  constructor() {
    effect((nettoyer) => {
      const id = this.id();
      void this.charger(id);
      // La réponse du service sinistres apparaît sans recharger la page
      const minuterie = setInterval(() => { if (!document.hidden) void this.charger(id); }, 5000);
      nettoyer(() => clearInterval(minuterie));
    });
  }

  libelle(statut: string): string {
    return STATUTS[statut]?.[0] ?? statut;
  }

  private async charger(id: string): Promise<void> {
    try {
      this.dossier.set(await this.api.lire<SinistreDetail>(`sinistres/${id}`));
      this.erreur.set('');
    } catch (e) {
      this.erreur.set(messageErreur(e));
    }
  }
}
