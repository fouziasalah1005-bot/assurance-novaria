package fr.novaria.iard.quittance.exception;

import fr.novaria.iard.commun.exception.RegleMetierException;

/** Traitement déjà en cours, reprise ou simulation non autorisée. */
public class TraitementImpossibleException extends RegleMetierException {

    public TraitementImpossibleException(String code, String message) {
        super(code, message);
    }

    public static TraitementImpossibleException enCours() {
        return new TraitementImpossibleException("TRAITEMENT_EN_COURS", "Ce traitement est déjà en cours d'exécution.");
    }
}
