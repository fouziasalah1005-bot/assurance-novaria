import { DemandeTarif, RisqueAuto, RisqueHabitation } from '../../core/models/modeles';
import { isoJour } from '../../shared/pipes/format';

const auto = (r: Partial<RisqueAuto>): RisqueAuto => ({
  vehicule: 'Peugeot 208', puissanceFiscale: 5, valeur: 16000, codePostal: '69003', dateNaissance: isoJour(0, -12 * 38),
  datePermis: isoJour(0, -12 * 18), bonusMalus: 0.5, sinistresResponsables: 0, resiliePourNonPaiement: false, ...r,
});
const habitation = (r: Partial<RisqueHabitation>): RisqueHabitation => ({
  typeLogement: 'APPARTEMENT', occupation: 'LOCATAIRE', surface: 45, codePostal: '69003', capitalMobilier: 12000, alarme: false,
  sinistres: 0, resiliePourNonPaiement: false, ...r,
});

/** Dossiers préremplis, ouverts depuis la page Use Case avec ?exemple=… */
export const EXEMPLES: Record<string, DemandeTarif> = {
  novice: {
    produit: 'AUTO', formule: 'TIERS_PLUS', fractionnement: 'MENSUEL',
    auto: auto({ vehicule: 'Renault Clio', valeur: 9000, dateNaissance: isoJour(0, -12 * 20), datePermis: isoJour(0, -6), bonusMalus: 1 }),
  },
  malus: { produit: 'AUTO', formule: 'TIERS', fractionnement: 'ANNUEL', auto: auto({ vehicule: 'Audi A3', puissanceFiscale: 8, bonusMalus: 1.8 }) },
  locataire: { produit: 'HABITATION', formule: 'CONFORT', fractionnement: 'MENSUEL', habitation: habitation({}) },
};

/** Seule la description du produit choisi est envoyée à l'API. */
export const corpsDemande = (d: DemandeTarif): DemandeTarif => (d.produit === 'AUTO' ? { ...d, habitation: undefined } : { ...d, auto: undefined });

/** Rien n'est inventé à la place de l'utilisateur : seuls les choix les plus courants sont proposés. */
export const demandeVierge = (): DemandeTarif => ({
  produit: 'AUTO', formule: 'TIERS_PLUS', fractionnement: 'MENSUEL',
  auto: auto({ vehicule: '', valeur: null, codePostal: '', dateNaissance: '', datePermis: '', bonusMalus: 1 }),
  habitation: habitation({ surface: null, codePostal: '', capitalMobilier: null }),
});

/** Saisie d'exemple, pour essayer la simulation en un clic. */
export const risquesExemple = () => ({ auto: auto({}), habitation: habitation({}) });
