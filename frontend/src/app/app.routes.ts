import { Routes } from '@angular/router';
import { reserve, visiteur } from './core/guards/auth.guard';

const titre = (t: string) => `${t} - Assurance IARD`;

export const routes: Routes = [
  { path: 'bienvenue', title: titre('Devis auto et habitation en ligne'), canActivate: [visiteur], loadComponent: () => import('./features/accueil/bienvenue').then((m) => m.Bienvenue) },
  { path: '', pathMatch: 'full', title: titre('Accueil'), canActivate: [reserve()], loadComponent: () => import('./features/accueil/accueil').then((m) => m.Accueil) },
  { path: 'souscription', title: titre('Nouveau contrat'), canActivate: [reserve('assure')], loadComponent: () => import('./features/souscription/souscription').then((m) => m.Souscription) },
  { path: 'devis', title: titre('Mes devis'), canActivate: [reserve('assure')], loadComponent: () => import('./features/souscription/devis').then((m) => m.MesDevis) },
  { path: 'contrats', title: titre('Contrats'), canActivate: [reserve()], loadComponent: () => import('./features/contrats/contrats').then((m) => m.Contrats) },
  { path: 'contrats/:id', title: titre('Contrat'), canActivate: [reserve()], loadComponent: () => import('./features/contrats/contrat').then((m) => m.FicheContrat) },
  { path: 'sinistres', title: titre('Sinistres'), canActivate: [reserve()], loadComponent: () => import('./features/sinistres/sinistres').then((m) => m.Sinistres) },
  { path: 'sinistres/declarer', title: titre('Déclarer un sinistre'), canActivate: [reserve('assure')], loadComponent: () => import('./features/sinistres/declaration').then((m) => m.Declaration) },
  { path: 'sinistres/:id', title: titre('Sinistre'), canActivate: [reserve()], loadComponent: () => import('./features/sinistres/sinistre').then((m) => m.FicheSinistre) },
  { path: 'quittances', title: titre('Paiements'), canActivate: [reserve()], loadComponent: () => import('./features/quittances/quittances').then((m) => m.Quittances) },
  { path: 'traitements', title: titre('Traitements'), canActivate: [reserve('gestionnaire')], loadComponent: () => import('./features/quittances/traitements').then((m) => m.Traitements) },
  { path: 'profil', title: titre('Mon profil'), canActivate: [reserve()], loadComponent: () => import('./features/profil/profil').then((m) => m.Profil) },
  { path: 'use-cases', title: titre('Use Case'), canActivate: [reserve()], loadComponent: () => import('./features/usecases/usecases').then((m) => m.UseCases) },
  { path: 'use-cases/:id', title: titre('Use Case'), canActivate: [reserve()], loadComponent: () => import('./features/usecases/usecases').then((m) => m.UseCases) },
  { path: '**', redirectTo: '' },
];
