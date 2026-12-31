import { DemandeTarif } from '../models/modeles';

const CLE = 'novaria.simulation';

/** Adresse de retour après la connexion : l'accueil enregistre alors le devis simulé par le visiteur. */
export const RETOUR_SIMULATION = '/?simulation=reprise';

/** La connexion passe par la page de Keycloak : la simulation attend dans l'onglet, puis en est effacée. */
export function garderSimulation(demande: DemandeTarif): void {
  sessionStorage.setItem(CLE, JSON.stringify(demande));
}

/** Lue une seule fois : recharger la page ne crée pas un second devis. */
export function reprendreSimulation(): DemandeTarif | null {
  const texte = sessionStorage.getItem(CLE);
  sessionStorage.removeItem(CLE);
  try {
    const demande = JSON.parse(texte ?? 'null') as DemandeTarif | null;
    return demande?.produit && demande.auto && demande.habitation ? demande : null;
  } catch {
    return null;
  }
}
