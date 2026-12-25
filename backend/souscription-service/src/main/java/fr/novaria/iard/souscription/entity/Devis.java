package fr.novaria.iard.souscription.entity;

import fr.novaria.iard.souscription.enums.Formule;
import fr.novaria.iard.souscription.enums.Fractionnement;
import fr.novaria.iard.souscription.enums.Produit;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Table « devis ». Les règles de validité sont dans DevisService. */
@Entity
@Table(name = "devis")
@Getter
@Setter
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Devis {

    @Id
    private UUID id;
    private String reference;
    private String assureId;
    @Enumerated(EnumType.STRING)
    private Produit produit;
    @Enumerated(EnumType.STRING)
    private Formule formule;
    @Enumerated(EnumType.STRING)
    private Fractionnement fractionnement;
    private String objetAssure;
    /** Réponses de l'assuré, au format JSON. */
    @Column(columnDefinition = "text")
    private String demande;
    private BigDecimal primeTtc;
    private BigDecimal montantEcheance;
    private LocalDate creeLe;
    private LocalDate expireLe;
    /** Renseigné à la souscription : un devis ne donne lieu qu'à un seul contrat. */
    private UUID contratId;
    @Version
    private long version;
}
