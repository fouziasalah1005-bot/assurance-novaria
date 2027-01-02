export type StatutDossier = 'DECLARE' | 'EN_INSTRUCTION' | 'EXPERTISE' | 'ACCEPTE' | 'REFUSE' | 'INDEMNISE';

export interface Page<T> {
  content: T[];
  page: { size: number; number: number; totalElements: number; totalPages: number };
}
export interface Dossier {
  id: string; numero: string; numeroContrat: string; nomAssure: string; type: string; dateSurvenance: string; declareLe: string;
  montantEstime: number; montantIndemnise: number | null; statut: StatutDossier; garantieAcquise: boolean; horsDelai: boolean;
}
export interface DossierDetail {
  resume: Dossier; lieu: string; description: string; analyse: string; franchise: number;
  montantExpertise: number | null; vetuste: number | null; suivants: StatutDossier[];
  etapes: { statut: StatutDossier; date: string; auteur: string; commentaire: string }[];
}
export interface Indicateur { statut: StatutDossier; nombre: number; indemnites: number }
