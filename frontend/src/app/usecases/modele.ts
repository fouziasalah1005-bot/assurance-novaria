import { Role } from '../coeur/auth';

export interface Etape {
  /** Position, dans le schéma, du composant qui agit à cette étape. */
  noeud: number;
  titre: string;
  detail: string;
  /** Règle d'assurance qui justifie l'étape. */
  metier?: string;
}
export interface Requete { methode: 'GET' | 'POST'; url: string; corps?: unknown; attendu?: string }
export interface Exemple {
  titre: string;
  acteur: string;
  situation: string;
  schema: string[];
  etapes: Etape[];
  resultat: string;
  /** Vocabulaire d'assurance utile pour comprendre l'exemple. */
  lexique?: { terme: string; sens: string }[];
  code?: { fichier: string; extrait: string };
  /** Écran de l'application où rejouer l'exemple. */
  ecran?: { libelle: string; lien: string; params?: Record<string, string>; role?: Role };
  /** Appel réel, sans effet sur les données. */
  direct?: { requete: Requete; role?: Role };
}
export interface Realisation {
  id: string;
  titre: string;
  apport: string;
  /** Ligne du CV illustrée. */
  cv: string;
  /** Besoin d'assurance, puis réponse technique. */
  metier: string;
  technique: string;
  technologies: string[];
  /** Vocabulaire technique : une notion, son rôle et une situation réelle. */
  notions?: { terme: string; role: string; cas: string }[];
  /** Deux exemples au maximum par réalisation. */
  exemples: [Exemple] | [Exemple, Exemple];
}
