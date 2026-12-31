package fr.novaria.iard.contrat.entity;

import fr.novaria.iard.contrat.enums.Fractionnement;
import fr.novaria.iard.contrat.enums.MotifFin;
import fr.novaria.iard.contrat.enums.Produit;
import fr.novaria.iard.contrat.enums.StatutContrat;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Table « contrat ». Les règles de gestion sont dans CycleVieContratService. */
@Entity
@Table(name = "contrat")
@Getter
@Setter
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Contrat {

    @Id
    private UUID id;
    private String numero;
    private UUID devisId;
    private String assureId;
    private String nomAssure;
    @Enumerated(EnumType.STRING)
    private Produit produit;
    private String formule;
    private String libelleFormule;
    /** Codes des garanties souscrites, séparés par des virgules. */
    private String garanties;
    @Enumerated(EnumType.STRING)
    private Fractionnement fractionnement;
    private String objetAssure;
    private BigDecimal primeTtc;
    private BigDecimal montantEcheance;
    private BigDecimal franchise;
    private String ibanFin;
    private LocalDate dateEffet;
    private LocalDate dateFin;
    private LocalDate suspenduDepuis;
    @Enumerated(EnumType.STRING)
    private StatutContrat statut;
    @Enumerated(EnumType.STRING)
    private MotifFin motifFin;
    private Instant signeLe;
    private String empreinteSignature;
    private boolean signeParYousign;
    private Instant creeLe;
    @Version
    private long version;
}
