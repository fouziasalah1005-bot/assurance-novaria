package fr.novaria.iard.contrat.client;

import com.fasterxml.jackson.databind.JsonNode;
import fr.novaria.iard.commun.exception.ServiceIndisponibleException;
import fr.novaria.iard.contrat.config.YousignProprietes;
import fr.novaria.iard.contrat.dto.DemandeYousignDto;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Appels REST vers l'API v3 de Yousign. Délais limités dans application.yml. */
@Component
public class YousignClient {

    private static final String DEMANDE = "/signature_requests/{id}";

    private final RestClient http;

    public YousignClient(RestClient.Builder http, YousignProprietes proprietes) {
        this.http = http.baseUrl(proprietes.url().toString())
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + proprietes.cleApi()).build();
    }

    /** Les quatre appels de Yousign : créer, joindre le PDF, ajouter le signataire, activer. */
    public DemandeYousignDto demanderSignature(String nom, UUID reference, Instant expireLe, byte[] pdf,
                                               Signataire signataire, String retour) {
        return appeler(() -> {
            String id = texte(poster("/signature_requests", Map.of("name", nom, "delivery_mode", "none",
                    "external_id", reference.toString(), "expiration_date", expireLe.toString())), "/id");
            JsonNode document = joindre(id, pdf);
            String documentId = texte(document, "/id");
            poster(DEMANDE + "/signers", Map.of(
                    "info", Map.of("first_name", signataire.prenom(), "last_name", signataire.nom(),
                            "email", signataire.email(), "locale", "fr"),
                    "signature_level", "electronic_signature",
                    "signature_authentication_mode", "otp_email",
                    "redirect_urls", Map.of("success", retour, "decline", retour, "error", retour),
                    "fields", List.of(Map.of("type", "signature", "document_id", documentId,
                            "page", 1, "x", 60, "y", 700))), id);
            JsonNode active = http.post().uri(DEMANDE + "/activate", id).retrieve().body(JsonNode.class);
            return new DemandeYousignDto(id, documentId, texte(document, "/sha256"),
                    texte(active, "/signers/0/signature_link"));
        });
    }

    public byte[] telecharger(String demandeId, String documentId) {
        return appeler(() -> http.get().uri(DEMANDE + "/documents/{document}/download", demandeId, documentId)
                .retrieve().body(byte[].class));
    }

    private JsonNode poster(String chemin, Object corps, Object... variables) {
        return http.post().uri(chemin, variables).contentType(MediaType.APPLICATION_JSON).body(corps)
                .retrieve().body(JsonNode.class);
    }

    private JsonNode joindre(String id, byte[] pdf) {
        var entetes = new HttpHeaders();
        entetes.setContentType(MediaType.APPLICATION_PDF);
        entetes.setContentDispositionFormData("file", "contrat.pdf");
        var formulaire = new LinkedMultiValueMap<String, Object>();
        formulaire.add("nature", "signable_document");
        formulaire.add("file", new HttpEntity<>(new ByteArrayResource(pdf), entetes));
        return http.post().uri(DEMANDE + "/documents", id).contentType(MediaType.MULTIPART_FORM_DATA)
                .body(formulaire).retrieve().body(JsonNode.class);
    }

    private static String texte(JsonNode reponse, String chemin) {
        String valeur = reponse == null ? "" : reponse.at(chemin).asText("");
        if (valeur.isEmpty()) {
            throw new RestClientException("Réponse de Yousign sans " + chemin);
        }
        return valeur;
    }

    private static <T> T appeler(Supplier<T> appel) {
        try {
            return appel.get();
        } catch (RestClientException e) {
            throw new ServiceIndisponibleException(
                    "La signature électronique ne répond pas. Votre contrat est conservé : réessayez dans quelques instants.", e);
        }
    }

    public record Signataire(String prenom, String nom, String email) {
    }
}
