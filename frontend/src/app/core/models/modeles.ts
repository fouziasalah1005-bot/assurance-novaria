export type Produit = 'AUTO' | 'HABITATION';
export type CodeFormule = 'TIERS' | 'TIERS_PLUS' | 'TOUS_RISQUES' | 'ESSENTIEL' | 'CONFORT' | 'INTEGRAL';
export type Fractionnement = 'ANNUEL' | 'SEMESTRIEL' | 'TRIMESTRIEL' | 'MENSUEL';

export interface Page<T> {
  content: T[];
  page: { size: number; number: number; totalElements: number; totalPages: number };
}
export interface Formule { code: CodeFormule; produit: Produit; libelle: string; franchise: number; garanties: string[] }
export interface RisqueAuto {
  vehicule: string; puissanceFiscale: number; valeur: number | null; codePostal: string; dateNaissance: string;
  datePermis: string; bonusMalus: number; sinistresResponsables: number; resiliePourNonPaiement: boolean;
}
export interface RisqueHabitation {
  typeLogement: 'APPARTEMENT' | 'MAISON'; occupation: 'LOCATAIRE' | 'PROPRIETAIRE'; surface: number | null; codePostal: string;
  capitalMobilier: number | null; alarme: boolean; sinistres: number; resiliePourNonPaiement: boolean;
}
export interface DemandeTarif {
  produit: Produit; formule: CodeFormule; fractionnement: Fractionnement;
  auto?: RisqueAuto; habitation?: RisqueHabitation;
}
export interface Tarif {
  primeHt: number; taxes: number; primeTtc: number; montantEcheance: number; echeancesParAn: number;
  franchise: number; garanties: string[]; detail: { libelle: string; impact: number }[];
}
export interface DevisDetail { devis: Devis; demande: DemandeTarif }
export interface Devis { id: string; reference: string; produit: Produit; formule: CodeFormule; fractionnement: Fractionnement; objetAssure: string; primeTtc: number; montantEcheance: number; expireLe: string; statut: string; contratId: string | null }
export interface SouscriptionCreee { contratId: string; numeroContrat: string; referenceDevis: string }
export interface Contrat {
  id: string; numero: string; nomAssure: string; produit: Produit; formule: CodeFormule; libelleFormule: string;
  fractionnement: Fractionnement; objetAssure: string; garanties: string[]; primeTtc: number; montantEcheance: number;
  franchise: number; ibanFin: string; dateEffet: string; dateFin: string | null; suspenduDepuis: string | null; statut: string;
  motifFin: string | null; signeLe: string | null; empreinteSignature: string | null; finRenonciation: string | null;
  renonciationPossible: boolean; resiliationPossible: boolean; resiliablePartirDu: string;
  signatureYousign: boolean; documentSigne: boolean; modificationPossible: boolean;
}
export interface Avenant {
  numero: string; dateEffet: string; creeLe: string; ancienneFormule: string; nouvelleFormule: string; ancienObjet: string;
  nouvelObjet: string; anciennePrime: number; nouvellePrime: number; ancienneEcheance: number; nouvelleEcheance: number;
}
/** Champs modifiables par avenant ; un champ absent garde sa valeur. */
export interface ModificationContrat {
  formule: CodeFormule; codePostal: string; vehicule?: string; puissanceFiscale?: number; valeur?: number | null;
  typeLogement?: RisqueHabitation['typeLogement']; surface?: number | null; capitalMobilier?: number | null;
}
export interface TypeSinistre { code: string; produit: Produit; libelle: string; garantie: string; delaiJoursOuvres: number }
export interface Sinistre {
  id: string; numero: string; numeroContrat: string; nomAssure: string; type: string; dateSurvenance: string; declareLe: string;
  montantEstime: number; montantIndemnise: number | null; statut: string; garantieAcquise: boolean; horsDelai: boolean;
}
export interface SinistreDetail {
  resume: Sinistre; contratId: string; lieu: string; description: string; analyse: string; franchise: number;
  montantExpertise: number | null; vetuste: number | null; suivants: string[];
  etapes: { statut: string; date: string; auteur: string; commentaire: string }[];
}
export interface Quittance {
  id: string; numero: string; contratId: string; numeroContrat: string; nomAssure: string; periodeDebut: string; periodeFin: string;
  dateEcheance: string; montant: number; statut: string; miseEnDemeureLe: string | null; suspendueLe: string | null; payeeLe: string | null;
}
export interface Execution {
  id: number; traitement: string; parametre: string; statut: string; debut: string | null; fin: string | null;
  lus: number; ecrits: number; creees: number; sansEcheance: number; anomalies: number; montant: number | null;
  nouveauxEssais: number; reprise: boolean; reprenable: boolean; cause: string | null;
}
export interface Notification { id: number; titre: string; message: string; lien: string | null; lue: boolean; creeLe: string }
export interface ReponseChatbot {
  texte: string; intention: string; confiance: number; action: { libelle: string; lien: string } | null; suggestions: string[];
}

/** Quittances pour lesquelles un paiement est encore possible. */
export const A_PAYER = ['EMISE', 'MISE_EN_DEMEURE', 'GARANTIES_SUSPENDUES'];
