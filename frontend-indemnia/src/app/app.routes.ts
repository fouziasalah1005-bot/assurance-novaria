import { Routes } from '@angular/router';
import { gestionnaire, visiteur } from './core/guards/auth.guard';

export const routes: Routes = [
  { path: 'connexion', title: 'Connexion - Indemnia', canActivate: [visiteur], loadComponent: () => import('./features/connexion/connexion').then((m) => m.Connexion) },
  { path: '', pathMatch: 'full', title: 'Dossiers - Indemnia', canActivate: [gestionnaire], loadComponent: () => import('./features/dossiers/dossiers').then((m) => m.Dossiers) },
  { path: 'dossiers/:id', title: 'Dossier - Indemnia', canActivate: [gestionnaire], loadComponent: () => import('./features/dossiers/dossier').then((m) => m.FicheDossier) },
  { path: '**', redirectTo: '' },
];
