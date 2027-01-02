import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { AuthService } from '../services/auth.service';
import { authInterceptor } from './auth.interceptor';

describe("Intercepteur d'authentification", () => {
  function preparer(connecte: boolean) {
    const auth = { connecte: () => connecte, jeton: () => Promise.resolve('jeton-de-test') };
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
        { provide: AuthService, useValue: auth },
      ],
    });
    return { http: TestBed.inject(HttpClient), serveur: TestBed.inject(HttpTestingController) };
  }

  it("ajoute le jeton aux appels vers l'API", async () => {
    const { http, serveur } = preparer(true);
    http.get('/api/v1/contrats').subscribe();
    await Promise.resolve();
    await Promise.resolve();
    expect(serveur.expectOne('/api/v1/contrats').request.headers.get('Authorization')).toBe('Bearer jeton-de-test');
  });

  it("n'envoie jamais le jeton ailleurs que vers l'API", () => {
    const { http, serveur } = preparer(true);
    http.get('https://autre-site.example/donnees').subscribe();
    expect(serveur.expectOne('https://autre-site.example/donnees').request.headers.has('Authorization')).toBe(false);
  });

  it("laisse passer sans jeton l'appel d'un visiteur", () => {
    const { http, serveur } = preparer(false);
    http.get('/api/v1/devis/formules').subscribe();
    expect(serveur.expectOne('/api/v1/devis/formules').request.headers.has('Authorization')).toBe(false);
  });
});
