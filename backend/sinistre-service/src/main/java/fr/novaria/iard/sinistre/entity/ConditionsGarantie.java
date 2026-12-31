package fr.novaria.iard.sinistre.entity;

import jakarta.persistence.Embeddable;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Garanties et franchise d'un contrat ; « jusquAu » est leur dernier jour, null pour les conditions actuelles. */
@Embeddable
public record ConditionsGarantie(String garanties, BigDecimal franchise, LocalDate jusquAu) {
}
