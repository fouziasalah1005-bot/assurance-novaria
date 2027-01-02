import { Component, inject } from '@angular/core';
import { RouterLink, RouterOutlet } from '@angular/router';
import { AuthService } from './core/services/auth.service';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink],
  template: `
    <a class="evitement" href="#contenu">Aller au contenu</a>
    @if (auth.autorise()) {
      <header>
        <a class="marque" routerLink="/"><img src="favicon.svg" alt="" width="32" height="32" />Indemnia</a>
        <span class="metier">Gestion des sinistres</span>
        <span class="compte"><strong>{{ auth.nom() }}</strong><small>Gestionnaire de sinistres</small></span>
        <button (click)="auth.deconnecter()">Se déconnecter</button>
      </header>
    }
    <main id="contenu" tabindex="-1"><router-outlet /></main>
  `,
  styles: `
    .evitement { position: absolute; left: -999px; }
    .evitement:focus { left: 1rem; top: 1rem; z-index: 50; background: #fff; padding: .6rem 1rem; }
    main:focus { outline: none; }
    header { display: flex; align-items: center; gap: 1rem; min-height: 64px; padding: .5rem max(1.25rem, calc((100vw - 1180px) / 2)); background: var(--marque-fonce); color: #fff; }
    .marque { display: flex; align-items: center; gap: .65rem; color: #fff; text-decoration: none; font: 700 1.3rem var(--titre); }
    .metier { color: #c7d7e6; padding-left: 1rem; border-left: 1px solid rgb(255 255 255 / .25); }
    .compte { margin-left: auto; display: grid; line-height: 1.25; text-align: right; }
    .compte small { color: #c7d7e6; }
    button { min-height: 40px; padding: 0 1rem; border: 1px solid rgb(255 255 255 / .4); border-radius: 9px; background: none; color: #fff; font-weight: 600; cursor: pointer; }
    button:hover { background: rgb(255 255 255 / .12); }
    @media (max-width: 700px) { .metier, .compte small { display: none; } }
  `,
})
export class App {
  readonly auth = inject(AuthService);
}
