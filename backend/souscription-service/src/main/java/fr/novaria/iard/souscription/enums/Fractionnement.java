package fr.novaria.iard.souscription.enums;

import java.math.BigDecimal;
import lombok.Getter;

/** Payer en plusieurs fois entraîne des frais de fractionnement. */
@Getter
public enum Fractionnement {
    ANNUEL(1, "1.00"), SEMESTRIEL(2, "1.02"), TRIMESTRIEL(4, "1.03"), MENSUEL(12, "1.05");

    private final int echeancesParAn;
    private final BigDecimal coefficient;

    Fractionnement(int echeancesParAn, String coefficient) {
        this.echeancesParAn = echeancesParAn;
        this.coefficient = new BigDecimal(coefficient);
    }
}
