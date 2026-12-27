import { HttpErrorResponse } from '@angular/common/http';
import { messageErreur } from './api';
import { EurosPipe, JourPipe } from './format';
import { demandeVierge } from './exemples';
import { DemandeTarif } from './modeles';
import { garderSimulation, reprendreSimulation } from './simulation-en-attente';

describe('Messages et formats', () => {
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

  it('formate montants et dates en français, sans décalage de jour', () => {
    expect(new EurosPipe().transform(1234.5).replace(/\s/g, ' ')).toBe('1 234,50 €');
    expect(new JourPipe().transform('2026-01-01')).toContain('1 janv. 2026');
    expect(new EurosPipe().transform(null)).toBe('–');
  });
});

describe('Simulation gardée pendant la connexion', () => {
  it('est rendue une seule fois, pour ne pas créer deux devis', () => {
    const demande: DemandeTarif = { ...demandeVierge(), formule: 'TOUS_RISQUES' };
    garderSimulation(demande);
    expect(reprendreSimulation()).toEqual(demande);
    expect(reprendreSimulation()).toBeNull();
  });

  it('ignore un contenu illisible', () => {
    sessionStorage.setItem('novaria.simulation', '{abîmé');
    expect(reprendreSimulation()).toBeNull();
  });
});
