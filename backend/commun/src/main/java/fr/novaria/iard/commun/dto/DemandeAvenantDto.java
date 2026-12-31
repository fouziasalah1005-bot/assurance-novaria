package fr.novaria.iard.commun.dto;

import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;

/**
 * Appel interne souscription-service > contrat-service : nouvelles conditions acceptées par l'assuré.
 * L'identifiant est le même si l'appel est renvoyé après une coupure : l'avenant n'est créé qu'une fois.
 */
public record DemandeAvenantDto(
        UUID avenantId, String formule, String libelleFormule, Set<String> garanties, BigDecimal franchise,
        String objetAssure, BigDecimal primeTtc, BigDecimal montantEcheance) {
}
