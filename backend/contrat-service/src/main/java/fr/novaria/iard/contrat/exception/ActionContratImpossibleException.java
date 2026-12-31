package fr.novaria.iard.contrat.exception;

import fr.novaria.iard.commun.exception.RegleMetierException;

/** Action incompatible avec l'état du contrat : signature, modification, renonciation ou résiliation. */
public class ActionContratImpossibleException extends RegleMetierException {

    public ActionContratImpossibleException(String code, String message) {
        super(code, message);
    }
}
