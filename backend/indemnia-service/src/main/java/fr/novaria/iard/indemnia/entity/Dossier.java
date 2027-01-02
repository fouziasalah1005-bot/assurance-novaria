package fr.novaria.iard.indemnia.entity;

import fr.novaria.iard.indemnia.enums.StatutDossier;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Dossier de sinistre à instruire. Son identifiant est celui du sinistre dans Novaria. */
@Entity
@Table(name = "dossier")
@Getter
@Setter
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Dossier {

    @Id
    private UUID id;
    private String numero;
    private String numeroContrat;
    private String nomAssure;
    private String type;
    private LocalDate dateSurvenance;
    private LocalDate declareLe;
    private String lieu;
    private String description;
    private BigDecimal montantEstime;
    private BigDecimal franchise;
    private boolean garantieAcquise;
    private boolean horsDelai;
    /** Analyse de couverture faite par Novaria, qui connaît le contrat. */
    @Column(name = "analyse_couverture")
    private String analyse;
    @Enumerated(EnumType.STRING)
    private StatutDossier statut;
    private BigDecimal montantExpertise;
    private Integer vetuste;
    private BigDecimal montantIndemnise;
    @Version
    private long version;
    @Builder.Default
    @ElementCollection
    @CollectionTable(name = "etape_dossier", joinColumns = @JoinColumn(name = "dossier_id"))
    @OrderColumn(name = "rang")
    private List<EtapeDossier> etapes = new ArrayList<>();
}
