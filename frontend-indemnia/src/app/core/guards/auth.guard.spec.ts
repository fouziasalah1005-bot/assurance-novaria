import { TestBed } from '@angular/core/testing';
import { ActivatedRouteSnapshot, RouterStateSnapshot, UrlTree, provideRouter } from '@angular/router';
import { AuthService } from '../services/auth.service';
import { gestionnaire } from './auth.guard';

describe('Accès aux dossiers', () => {
  function entrer(autorise: boolean, url: string) {
    TestBed.configureTestingModule({ providers: [provideRouter([]), { provide: AuthService, useValue: { autorise: () => autorise } }] });
    return TestBed.runInInjectionContext(() => gestionnaire({} as ActivatedRouteSnapshot, { url } as RouterStateSnapshot));
  }

  it('laisse passer un gestionnaire de sinistres', () => {
    expect(entrer(true, '/')).toBe(true);
  });

  it('renvoie les autres vers la connexion, puis au dossier demandé', () => {
    const cible = entrer(false, '/dossiers/42') as UrlTree;
    expect(cible.toString()).toBe('/connexion?retour=%2Fdossiers%2F42');
  });
});
