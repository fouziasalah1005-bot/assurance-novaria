package fr.novaria.iard.quittance.dto;

import fr.novaria.iard.quittance.enums.EtatTraitement;

/** Dernière exécution connue du traitement demandé, quel que soit le pod qui le réalise. */
public record EtatTraitementDto(long execution, EtatTraitement etat) {
}
