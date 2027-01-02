package fr.novaria.iard.souscription.client;

import fr.novaria.iard.commun.config.CorrelationFiltre;
import fr.novaria.iard.commun.dto.AvenantCreeDto;
import fr.novaria.iard.commun.dto.ContratCreeDto;
import fr.novaria.iard.commun.dto.DemandeAvenantDto;
import fr.novaria.iard.commun.dto.DemandeContratDto;
import fr.novaria.iard.commun.exception.ServiceIndisponibleException;
import fr.novaria.iard.commun.securite.PasserelleAuthenticationFilter;
import fr.novaria.iard.commun.securite.Utilisateur;
import fr.novaria.iard.souscription.exception.SouscriptionRefuseeException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Appels REST vers contrat-service, au nom de l'assuré connecté. Délais limités dans application.yml. */
@Component
public class ContratClient {

    private final RestClient http;
    private final String secret;

    public ContratClient(RestClient.Builder http, @Value("${iard.contrat-service.url}") String url,
                         @Value("${iard.passerelle.secret}") String secret) {
        this.http = http.baseUrl(url).build();
        this.secret = secret;
    }

    public ContratCreeDto creer(DemandeContratDto demande, Utilisateur assure) {
        try {
            return http.post().uri("/api/v1/contrats")
                    .contentType(MediaType.APPLICATION_JSON)
                    .headers(h -> identifier(h, assure))
                    .body(demande).retrieve().body(ContratCreeDto.class);
        } catch (RestClientException e) {
            throw new ServiceIndisponibleException(
                    "Le contrat n'a pas pu être créé. Votre devis reste valable : réessayez dans quelques instants.", e);
        }
    }

    public AvenantCreeDto modifier(UUID contratId, DemandeAvenantDto demande, Utilisateur assure) {
        try {
            return http.post().uri("/api/v1/contrats/{id}/avenants", contratId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .headers(h -> identifier(h, assure))
                    .body(demande).retrieve().body(AvenantCreeDto.class);
        } catch (HttpClientErrorException.UnprocessableEntity e) {
            // Règle de gestion du contrat : le motif est utile à l'assuré
            ProblemDetail motif = e.getResponseBodyAs(ProblemDetail.class);
            throw new SouscriptionRefuseeException("MODIFICATION_IMPOSSIBLE",
                    motif == null ? "Ce contrat ne peut pas être modifié." : motif.getDetail());
        } catch (RestClientException e) {
            throw new ServiceIndisponibleException(
                    "Votre contrat n'a pas pu être modifié. Réessayez dans quelques instants.", e);
        }
    }

    private void identifier(HttpHeaders h, Utilisateur assure) {
        h.set(PasserelleAuthenticationFilter.SECRET, secret);
        h.set(PasserelleAuthenticationFilter.ID, assure.id());
        // Kong ne transmet jamais le rôle « service » : un navigateur ne peut pas créer de contrat directement
        h.set(PasserelleAuthenticationFilter.ROLE, "assure,service");
        if (assure.nom() != null) {
            h.set(PasserelleAuthenticationFilter.NOM, URLEncoder.encode(assure.nom(), StandardCharsets.UTF_8));
        }
        if (MDC.get(CorrelationFiltre.CLE) != null) {
            h.set(CorrelationFiltre.ENTETE, MDC.get(CorrelationFiltre.CLE));
        }
    }
}
