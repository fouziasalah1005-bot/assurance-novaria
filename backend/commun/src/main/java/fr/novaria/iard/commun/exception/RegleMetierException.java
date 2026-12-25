package fr.novaria.iard.commun.exception;

import lombok.Getter;

/** Violation d'une règle de gestion : traduite en HTTP 422 avec un code exploitable par le front. */
@Getter
public class RegleMetierException extends RuntimeException {

    private final String code;

    public RegleMetierException(String code, String message) {
        super(message);
        this.code = code;
    }
}
