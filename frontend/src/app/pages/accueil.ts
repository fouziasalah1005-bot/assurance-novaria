import { Component, inject } from '@angular/core';
import { Auth } from '../coeur/auth';
import { AccueilAssure } from './accueil-assure';
import { Pilotage } from './pilotage';

@Component({
  selector: 'app-accueil',
  imports: [AccueilAssure, Pilotage],
  template: `@if (auth.gestionnaire()) { <app-pilotage /> } @else { <app-accueil-assure /> }`,
})
export class Accueil {
  readonly auth = inject(Auth);
}
