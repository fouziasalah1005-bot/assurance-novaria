package fr.novaria.iard.quittance.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Demande de paiement envoyée à l'assuré, une par quittance. */
@Entity
@Table(name = "appel_cotisation")
@Getter
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AppelCotisation {

    @Id
    private UUID quittanceId;
    private String objet;
    private BigDecimal montant;
    @Column(name = "a_payer_avant")
    private LocalDate aPayerAvant;
    private Instant genereLe;
}
