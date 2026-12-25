package fr.novaria.iard.commun.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

/** Appel interne souscription-service > contrat-service : conditions acceptées par l'assuré connecté. */
public record DemandeContratDto(
        UUID devisId, String produit, String formule, String libelleFormule, Set<String> garanties,
        BigDecimal franchise, String fractionnement, String objetAssure, BigDecimal primeTtc,
        BigDecimal montantEcheance, String ibanFin, LocalDate dateEffet) {
}
