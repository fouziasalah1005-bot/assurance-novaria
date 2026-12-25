package fr.novaria.iard.commun.exception;

/** Un autre micro-service n'a pas répondu : traduite en HTTP 503. */
public class ServiceIndisponibleException extends RuntimeException {

    public ServiceIndisponibleException(String message, Throwable cause) {
        super(message, cause);
    }
}
