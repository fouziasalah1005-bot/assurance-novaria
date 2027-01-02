package fr.novaria.iard.commun.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Faits déclarés par l'assuré, et analyse de couverture faite par Novaria à partir du contrat. */
public record DeclarationSinistre(
        LocalDate dateSurvenance, LocalDate declareLe, String lieu, String description, BigDecimal montantEstime,
        BigDecimal franchise, boolean horsDelai, String analyse) {
}
