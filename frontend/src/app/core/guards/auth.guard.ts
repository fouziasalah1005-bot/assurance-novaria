import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService, Role } from '../services/auth.service';

/** Page d'accueil des visiteurs : une personne déjà connectée va directement dans son espace. */
export const visiteur: CanActivateFn = () => !inject(AuthService).connecte() || inject(Router).createUrlTree(['/']);

/** Garde de confort : la vraie protection est appliquée par Kong (jeton) et par chaque micro-service (rôles). */
export const reserve = (role?: Role): CanActivateFn => (_, etat) => {
  const auth = inject(AuthService);
  const router = inject(Router);
  if (!auth.connecte()) {
    return router.createUrlTree(['/bienvenue'], { queryParams: etat.url === '/' ? {} : { retour: etat.url } });
  }
  return !role || auth.role() === role ? true : router.createUrlTree(['/']);
};
