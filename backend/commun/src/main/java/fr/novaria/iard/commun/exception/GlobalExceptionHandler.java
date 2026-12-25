package fr.novaria.iard.commun.exception;

import java.util.LinkedHashMap;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** Point unique de traduction des exceptions en réponses HTTP, au format « Problem Details » (RFC 9457). */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(RegleMetierException.class)
    ProblemDetail regleMetier(RegleMetierException e) {
        return probleme(HttpStatus.UNPROCESSABLE_ENTITY, "Règle de gestion non respectée", e.getMessage(), e.getCode());
    }

    @ExceptionHandler(RessourceIntrouvableException.class)
    ProblemDetail introuvable(RessourceIntrouvableException e) {
        return probleme(HttpStatus.NOT_FOUND, "Ressource introuvable", e.getMessage(), "INTROUVABLE");
    }

    @ExceptionHandler(ServiceIndisponibleException.class)
    ProblemDetail serviceIndisponible(ServiceIndisponibleException e) {
        log.warn("Service indisponible", e);
        return probleme(HttpStatus.SERVICE_UNAVAILABLE, "Service indisponible", e.getMessage(), "SERVICE_INDISPONIBLE");
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    ProblemDetail conflit(OptimisticLockingFailureException e) {
        return probleme(HttpStatus.CONFLICT, "Modification concurrente",
                "Ce dossier vient d'être modifié par une autre personne. Rechargez-le avant de recommencer.", "CONFLIT");
    }

    @ExceptionHandler(AccessDeniedException.class)
    ProblemDetail accesRefuse(AccessDeniedException e) {
        return probleme(HttpStatus.FORBIDDEN, "Accès refusé", "Votre rôle ne permet pas cette action.", "ACCES_REFUSE");
    }

    /** Erreur imprévue : la trace reste dans les logs, l'appelant ne reçoit aucun détail technique. */
    @ExceptionHandler(Exception.class)
    ProblemDetail imprevue(Exception e) {
        log.error("Erreur imprévue", e);
        return probleme(HttpStatus.INTERNAL_SERVER_ERROR, "Erreur interne",
                "Une erreur est survenue. Réessayez dans quelques instants.", "ERREUR_INTERNE");
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException e, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        Map<String, String> champs = new LinkedHashMap<>();
        e.getBindingResult().getFieldErrors().forEach(f -> champs.putIfAbsent(f.getField(), f.getDefaultMessage()));
        ProblemDetail detail = probleme(HttpStatus.BAD_REQUEST, "Saisie invalide",
                "Certains champs sont absents ou incorrects.", "VALIDATION");
        detail.setProperty("champs", champs);
        return ResponseEntity.badRequest().body(detail);
    }

    private static ProblemDetail probleme(HttpStatus statut, String titre, String message, String code) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(statut, message);
        detail.setTitle(titre);
        detail.setProperty("code", code);
        return detail;
    }
}
