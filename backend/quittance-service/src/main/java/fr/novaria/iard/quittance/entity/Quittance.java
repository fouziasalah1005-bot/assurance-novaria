package fr.novaria.iard.quittance.entity;

import fr.novaria.iard.quittance.enums.StatutQuittance;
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

/** Table « quittance ». Les règles sont dans QuittanceService (paiement) et RelanceService (impayé). */
@Entity
@Table(name = "quittance")
@Getter
@Setter
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Quittance {

    @Id
    private UUID id;
    private String numero;
    private UUID contratId;
    private String numeroContrat;
    private String assureId;
    private String nomAssure;
    private LocalDate periodeDebut;
    private LocalDate periodeFin;
    private LocalDate dateEcheance;
    private BigDecimal montant;
    @Enumerated(EnumType.STRING)
    private StatutQuittance statut;
    private boolean charge;
    private LocalDate miseEnDemeureLe;
    private LocalDate suspendueLe;
    private LocalDate payeeLe;
    @Version
    private long version;
}
