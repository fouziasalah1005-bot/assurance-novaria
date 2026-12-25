package fr.novaria.iard.sinistre.exception;

import fr.novaria.iard.commun.exception.RegleMetierException;

/** Date future ou type de sinistre incompatible avec le contrat. */
public class DeclarationInvalideException extends RegleMetierException {

    public DeclarationInvalideException(String code, String message) {
        super(code, message);
    }
}
