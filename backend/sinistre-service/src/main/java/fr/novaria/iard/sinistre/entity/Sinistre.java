package fr.novaria.iard.sinistre.entity;

import fr.novaria.iard.sinistre.enums.StatutSinistre;
import fr.novaria.iard.sinistre.enums.TypeSinistre;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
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

/** Table « sinistre ». Les règles d'instruction sont dans InstructionService. */
@Entity
@Table(name = "sinistre")
@Getter
@Setter
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Sinistre {

    @Id
    private UUID id;
    private String numero;
    private UUID contratId;
    private String numeroContrat;
    private String assureId;
    private String nomAssure;
    @Enumerated(EnumType.STRING)
    private TypeSinistre type;
    private LocalDate dateSurvenance;
    private LocalDate declareLe;
    private String lieu;
    private String description;
    private BigDecimal montantEstime;
    private BigDecimal franchise;
    private boolean garantieAcquise;
    private boolean horsDelai;
    @Column(name = "explication")
    private String analyse;
    @Enumerated(EnumType.STRING)
    private StatutSinistre statut;
    private BigDecimal montantExpertise;
    private Integer vetuste;
    private BigDecimal montantIndemnise;
    @Version
    private long version;
    @Builder.Default
    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "etape_sinistre", joinColumns = @JoinColumn(name = "sinistre_id"))
    @OrderColumn(name = "rang")
    private List<EtapeSinistre> etapes = new ArrayList<>();
}
