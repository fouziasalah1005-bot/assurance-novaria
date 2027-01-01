import { demandeVierge } from '../../features/souscription/exemples';
import { DemandeTarif } from '../models/modeles';
import { garderSimulation, reprendreSimulation } from './simulation.storage';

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
