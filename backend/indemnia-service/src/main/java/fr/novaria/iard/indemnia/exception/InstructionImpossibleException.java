package fr.novaria.iard.indemnia.exception;

import fr.novaria.iard.commun.exception.RegleMetierException;

/** Étape interdite, motif ou montant manquant, garantie non acquise. */
public class InstructionImpossibleException extends RegleMetierException {

    public InstructionImpossibleException(String code, String message) {
        super(code, message);
    }
}
