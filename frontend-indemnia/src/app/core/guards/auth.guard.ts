import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from '../services/auth.service';

/** Garde de confort : la vraie protection est appliquée par Kong (jeton) et par indemnia-service (rôle). */
export const gestionnaire: CanActivateFn = (_, etat) =>
  inject(AuthService).autorise() ||
  inject(Router).createUrlTree(['/connexion'], { queryParams: etat.url === '/' ? {} : { retour: etat.url } });

export const visiteur: CanActivateFn = () => !inject(AuthService).autorise() || inject(Router).createUrlTree(['/']);
