package fr.novaria.iard.contrat.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.ErrorResponseException;

/** Webhook dont l'origine n'est pas prouvée (401) ou dont le contenu est illisible (400). */
public class WebhookRefuseException extends ErrorResponseException {

    public WebhookRefuseException(HttpStatus statut, String message) {
        super(statut);
        setDetail(message);
    }
}
