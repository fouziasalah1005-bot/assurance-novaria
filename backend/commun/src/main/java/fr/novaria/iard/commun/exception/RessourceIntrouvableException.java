package fr.novaria.iard.commun.exception;

public class RessourceIntrouvableException extends RuntimeException {

    public RessourceIntrouvableException(String ressource, Object identifiant) {
        super("%s introuvable : %s".formatted(ressource, identifiant));
    }
}
