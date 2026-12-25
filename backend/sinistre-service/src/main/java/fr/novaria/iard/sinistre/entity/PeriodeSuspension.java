package fr.novaria.iard.sinistre.entity;

import jakarta.persistence.Embeddable;
import java.time.LocalDate;

/** Du jour de la suspension au jour du paiement inclus : les garanties reprennent le lendemain. */
@Embeddable
public record PeriodeSuspension(LocalDate debut, LocalDate fin) {
}
