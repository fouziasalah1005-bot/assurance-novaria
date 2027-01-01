import { Component, input } from '@angular/core';
import { NgForm, NgModel } from '@angular/forms';

/** Champ de formulaire : libellé, saisie, aide, et le problème écrit juste en dessous. */
@Component({
  selector: 'app-champ',
  template: `
    <label class="champ">{{ libelle() }}<ng-content />
      @if (erreur(); as e) { <small class="erreur">{{ e }}</small> } @else if (aide()) { <small>{{ aide() }}</small> }
    </label>`,
  styles: `:host { display: block; min-width: 0; }`,
})
export class Champ {
  readonly libelle = input.required<string>();
  readonly aide = input('');
  readonly erreur = input('');
}

/** Rien pendant la saisie : l'erreur apparaît après l'envoi, et disparaît dès que la valeur est bonne. */
export function erreurDe(formulaire: NgForm, champ: NgModel): string {
  const e = formulaire.submitted ? champ.errors : null;
  if (!e) return '';
  if (e['required']) return 'À compléter';
  if (e['pattern']) return '5 chiffres, par exemple 69003';
  if (e['min']) return `Minimum ${e['min'].min.toLocaleString('fr-FR')}`;
  if (e['max']) return `Maximum ${e['max'].max.toLocaleString('fr-FR')}`;
  return 'Valeur incorrecte';
}
