import { Pipe, PipeTransform } from '@angular/core';

const EUROS = new Intl.NumberFormat('fr-FR', { style: 'currency', currency: 'EUR' });
const JOUR = new Intl.DateTimeFormat('fr-FR', { day: 'numeric', month: 'short', year: 'numeric' });
const INSTANT = new Intl.DateTimeFormat('fr-FR', { day: 'numeric', month: 'short', hour: '2-digit', minute: '2-digit' });

/** Date locale au format AAAA-MM-JJ, avec un décalage éventuel. */
export function isoJour(decalageJours = 0, decalageMois = 0): string {
  const d = new Date();
  d.setMonth(d.getMonth() + decalageMois, d.getDate() + decalageJours);
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
}

@Pipe({ name: 'euros' })
export class EurosPipe implements PipeTransform {
  transform(valeur: number | null | undefined): string {
    return valeur == null ? '–' : EUROS.format(valeur);
  }
}

@Pipe({ name: 'jour' })
export class JourPipe implements PipeTransform {
  transform(valeur: string | null | undefined, avecHeure = false): string {
    if (!valeur) return '–';
    // Une date seule est interprétée en heure locale, sinon elle peut reculer d'un jour
    const date = new Date(valeur.length === 10 ? `${valeur}T00:00` : valeur);
    return (avecHeure ? INSTANT : JOUR).format(date);
  }
}

@Pipe({ name: 'nombre' })
export class NombrePipe implements PipeTransform {
  transform(valeur: number): string {
    return valeur.toLocaleString('fr-FR');
  }
}

const LIBELLES: Record<string, string> = {
  RESPONSABILITE_CIVILE: 'Responsabilité civile', BRIS_DE_GLACE: 'Bris de glace', VOL: 'Vol', INCENDIE: 'Incendie',
  DOMMAGES_TOUS_ACCIDENTS: 'Dommages tous accidents', DEGAT_DES_EAUX: 'Dégât des eaux',
  CATASTROPHE_NATURELLE: 'Catastrophe naturelle', ASSISTANCE: 'Assistance',
  ANNUEL: 'Annuel', SEMESTRIEL: 'Semestriel', TRIMESTRIEL: 'Trimestriel', MENSUEL: 'Mensuel',
  AUTO: 'Auto', HABITATION: 'Habitation',
  RENONCIATION: 'Renonciation dans les 14 jours', RESILIATION_INFRA_ANNUELLE: "Résiliation à la demande de l'assuré",
  NON_PAIEMENT: 'Non-paiement', DECISION_ASSUREUR: "Décision de l'assureur",
  generationQuittances: 'Génération des quittances', relancesImpayes: 'Relance des impayés',
};

@Pipe({ name: 'libelle' })
export class LibellePipe implements PipeTransform {
  transform(code: string | null | undefined): string {
    return code ? (LIBELLES[code] ?? code) : '–';
  }
}
