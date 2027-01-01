export interface Etape {
  /** Position, dans le schéma, de l'étape du parcours concernée. */
  noeud: number;
  titre: string;
  detail: string;
  /** Règle d'assurance qui justifie l'étape. */
  metier: string;
}
export interface Exemple {
  titre: string;
  acteur: string;
  situation: string;
  schema: string[];
  etapes: Etape[];
  resultat: string;
  /** Vocabulaire d'assurance utile pour comprendre l'exemple. */
  lexique: { terme: string; sens: string }[];
  /** Écran de l'application où vivre l'exemple. */
  ecran: { libelle: string; lien: string; params?: Record<string, string> };
}
export interface Fiche {
  id: string;
  titre: string;
  apport: string;
  /** Besoin d'assurance auquel répond le use case. */
  metier: string;
  /** Deux exemples au maximum par fiche. */
  exemples: [Exemple] | [Exemple, Exemple];
}
