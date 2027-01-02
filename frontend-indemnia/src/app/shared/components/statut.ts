import { Component, computed, input } from '@angular/core';
import { StatutDossier } from '../../core/models/modeles';

type Ton = 'ok' | 'attente' | 'cours' | 'alerte';

export const STATUTS: Record<StatutDossier, [string, Ton]> = {
  DECLARE: ['À prendre en charge', 'attente'], EN_INSTRUCTION: ["En cours d'étude", 'cours'], EXPERTISE: ['En expertise', 'cours'],
  ACCEPTE: ['Accepté', 'ok'], REFUSE: ['Refusé', 'alerte'], INDEMNISE: ['Indemnisé', 'ok'],
};

@Component({
  selector: 'app-statut',
  template: `<span [class]="ton()">{{ libelle() }}</span>`,
  styles: `
    span { display: inline-flex; align-items: center; gap: .4rem; border-radius: 6px; padding: .16rem .55rem; font-size: .84rem;
      font-weight: 600; white-space: nowrap; }
    span::before { content: ''; width: .5rem; height: .5rem; border-radius: 50%; background: currentColor; }
    .ok { background: var(--vert-pale); color: var(--vert); }
    .attente { background: var(--safran-pale); color: var(--safran-encre); }
    .cours { background: var(--bleu-pale); color: var(--bleu); }
    .alerte { background: var(--rouge-pale); color: var(--rouge); }
  `,
})
export class Statut {
  readonly code = input.required<StatutDossier>();
  readonly libelle = computed(() => STATUTS[this.code()][0]);
  readonly ton = computed(() => STATUTS[this.code()][1]);
}
