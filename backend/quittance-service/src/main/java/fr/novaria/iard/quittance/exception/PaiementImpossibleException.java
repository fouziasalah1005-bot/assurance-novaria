package fr.novaria.iard.quittance.exception;

import fr.novaria.iard.commun.exception.RegleMetierException;

/** Quittance déjà réglée, annulée ou contrat résilié. */
public class PaiementImpossibleException extends RegleMetierException {

    public PaiementImpossibleException(String code, String message) {
        super(code, message);
    }
}
