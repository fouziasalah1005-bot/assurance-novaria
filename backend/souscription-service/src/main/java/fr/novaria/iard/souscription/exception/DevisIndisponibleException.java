package fr.novaria.iard.souscription.exception;

import fr.novaria.iard.commun.exception.RegleMetierException;

/** Devis expiré ou déjà transformé en contrat. */
public class DevisIndisponibleException extends RegleMetierException {

    public DevisIndisponibleException(String code, String message) {
        super(code, message);
    }
}
