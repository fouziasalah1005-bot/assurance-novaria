package fr.novaria.iard.souscription.exception;

import fr.novaria.iard.commun.exception.RegleMetierException;

/** Risque refusé, date d'effet ou IBAN incorrect. */
public class SouscriptionRefuseeException extends RegleMetierException {

    public SouscriptionRefuseeException(String code, String message) {
        super(code, message);
    }
}
