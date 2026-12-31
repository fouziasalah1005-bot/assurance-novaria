package fr.novaria.iard.contrat.dto;

import java.time.Instant;

/** Page de Yousign où l'assuré signe son contrat. */
public record LienSignatureDto(String lien, Instant expireLe) {
}
