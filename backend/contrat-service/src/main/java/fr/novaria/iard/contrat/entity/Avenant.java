package fr.novaria.iard.contrat.entity;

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

/** Table « avenant » : une modification du contrat, jamais corrigée après coup. */
@Entity
@Table(name = "avenant")
@Getter
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Avenant {

    @Id
    private UUID id;
    private UUID contratId;
    /** 1 pour le premier avenant du contrat, 2 pour le suivant. */
    private int rang;
    private LocalDate dateEffet;
    private String ancienneFormule;
    private String nouvelleFormule;
    private String ancienObjet;
    private String nouvelObjet;
    private BigDecimal anciennePrime;
    private BigDecimal nouvellePrime;
    private BigDecimal ancienneEcheance;
    private BigDecimal nouvelleEcheance;
    private Instant creeLe;
}
