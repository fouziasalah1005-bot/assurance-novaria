package fr.novaria.iard.souscription.dto;

/** Le devis et les réponses de l'assuré, pour reprendre la souscription là où elle s'est arrêtée. */
public record DevisDetailDto(DevisDto devis, DemandeTarifDto demande) {
}
