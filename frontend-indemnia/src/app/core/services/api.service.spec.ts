import { HttpErrorResponse } from '@angular/common/http';
import { messageErreur } from './api.service';

describe('Messages d’erreur', () => {
  it('affiche la phrase métier renvoyée par le serveur', () => {
    const erreur = new HttpErrorResponse({ status: 422, error: { detail: 'Ce devis a expiré.' } });
    expect(messageErreur(erreur)).toBe('Ce devis a expiré.');
  });

  it('détaille les champs refusés', () => {
    const erreur = new HttpErrorResponse({ status: 400, error: { detail: 'Saisie invalide.', champs: { iban: 'IBAN requis' } } });
    expect(messageErreur(erreur)).toBe('Saisie invalide. IBAN requis');
  });

  it('reste lisible quand un service est arrêté', () => {
    expect(messageErreur(new HttpErrorResponse({ status: 502 }))).toContain('ne répond pas');
  });
});
