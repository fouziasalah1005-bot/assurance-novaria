import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { from, switchMap } from 'rxjs';
import { AuthService } from '../services/auth.service';

/** Intercepte chaque appel vers l'API, clone la requête et y ajoute le jeton : Authorization: Bearer. */
export const authInterceptor: HttpInterceptorFn = (requete, suite) => {
  const auth = inject(AuthService);
  if (!requete.url.startsWith('/api/') || !auth.connecte()) {
    return suite(requete);
  }
  return from(auth.jeton()).pipe(
    switchMap((jeton) => suite(requete.clone({ setHeaders: { Authorization: `Bearer ${jeton}` } }))),
  );
};
