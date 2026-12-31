import { Component, computed, input } from '@angular/core';

type Ton = 'ok' | 'attente' | 'cours' | 'alerte' | 'neutre';

export const STATUTS: Record<string, [string, Ton]> = {
  EN_ATTENTE_SIGNATURE: ['À signer', 'attente'], ACTIF: ['Actif', 'ok'], SUSPENDU: ['Suspendu', 'alerte'],
  RESILIE: ['Terminé', 'neutre'],
  VALIDE: ['Valable', 'ok'], TRANSFORME: ['Contrat créé', 'neutre'], EXPIRE: ['Expiré', 'attente'],
  DECLARE: ['Déclaré', 'attente'], EN_INSTRUCTION: ["En cours d'étude", 'cours'], EXPERTISE: ['En expertise', 'cours'],
  ACCEPTE: ['Accepté', 'ok'], REFUSE: ['Refusé', 'alerte'], INDEMNISE: ['Indemnisé', 'ok'],
  EMISE: ['À payer', 'attente'], MISE_EN_DEMEURE: ['Mise en demeure', 'alerte'],
  GARANTIES_SUSPENDUES: ['Garanties suspendues', 'alerte'], RESILIATION: ['Résiliation', 'alerte'],
  PAYEE: ['Payée', 'ok'], ANNULEE: ['Annulée', 'neutre'],
  STARTING: ['Démarrage', 'cours'], STARTED: ['En cours', 'cours'], COMPLETED: ['Terminé', 'ok'], FAILED: ['Échec', 'alerte'],
};

@Component({
  selector: 'app-statut',
  template: `<span [class]="ton()">{{ libelle() }}</span>`,
  styles: `
    span { display: inline-flex; align-items: center; gap: .4rem; border-radius: 6px; padding: .16rem .55rem; font-size: .84rem;
      font-weight: 600; white-space: nowrap; }
    span::before { content: ''; width: .5rem; height: .5rem; border-radius: 50%; background: currentColor; }
    .ok { background: var(--sapin-pale); color: var(--sapin); }
    .attente { background: var(--safran-pale); color: var(--safran-encre); }
    .cours { background: var(--bleu-pale); color: var(--bleu); }
    .alerte { background: var(--rouge-pale); color: var(--rouge); }
    .neutre { background: #e9edeb; color: var(--encre-2); }
  `,
})
export class Statut {
  readonly code = input.required<string>();
  readonly libelle = computed(() => STATUTS[this.code()]?.[0] ?? this.code());
  readonly ton = computed(() => STATUTS[this.code()]?.[1] ?? 'neutre');
}
