package fr.novaria.iard.quittance.entity;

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

/** Copie locale du contrat, alimentée par Kafka et lue par le traitement de génération. */
@Entity
@Table(name = "contrat_a_facturer")
@Getter
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ContratAFacturer {

    @Id
    private UUID id;
    private String numero;
    private String assureId;
    private String nomAssure;
    private String fractionnement;
    private BigDecimal montantEcheance;
    /** Compte à prélever ; null si l'IBAN a déjà été contrôlé à la souscription. */
    private String iban;
    private LocalDate dateEffet;
    private LocalDate dateFin;
    private boolean actif;
    private boolean charge;
    private Instant majLe;
}
