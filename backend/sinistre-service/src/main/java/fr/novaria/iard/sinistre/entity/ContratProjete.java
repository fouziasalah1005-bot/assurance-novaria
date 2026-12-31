package fr.novaria.iard.sinistre.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Copie locale du contrat : une déclaration reste possible même si contrat-service est arrêté. */
@Entity
@Table(name = "contrat_projete")
@Getter
@Setter
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ContratProjete {

    @Id
    private UUID id;
    private String numero;
    private String assureId;
    private String nomAssure;
    private String produit;
    /** Codes des garanties, séparés par des virgules. */
    private String garanties;
    private BigDecimal franchise;
    private LocalDate dateEffet;
    private LocalDate dateFin;
    private LocalDate suspenduDepuis;
    private Instant majLe;
    @Builder.Default
    @ElementCollection
    @CollectionTable(name = "suspension_contrat", joinColumns = @JoinColumn(name = "contrat_id"))
    private Set<PeriodeSuspension> suspensionsPassees = new HashSet<>();
    /** Garanties et franchises remplacées par un avenant. */
    @Builder.Default
    @ElementCollection
    @CollectionTable(name = "conditions_contrat", joinColumns = @JoinColumn(name = "contrat_id"))
    private Set<ConditionsGarantie> conditionsPassees = new HashSet<>();
}
