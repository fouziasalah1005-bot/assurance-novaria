package fr.novaria.iard.contrat.exception;

import fr.novaria.iard.commun.exception.RegleMetierException;

/** Code de signature incorrect ou expiré. */
public class SignatureInvalideException extends RegleMetierException {

    public SignatureInvalideException(String code, String message) {
        super(code, message);
    }
}
