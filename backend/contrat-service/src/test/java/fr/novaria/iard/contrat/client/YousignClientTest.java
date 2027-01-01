package fr.novaria.iard.contrat.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import fr.novaria.iard.commun.exception.ServiceIndisponibleException;
import fr.novaria.iard.contrat.config.YousignProprietes;
import fr.novaria.iard.contrat.dto.DemandeYousignDto;
import java.net.URI;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/** Ce qui est réellement envoyé à Yousign, sans réseau : MockRestServiceServer répond à sa place. */
class YousignClientTest {

    private static final String API = "http://yousign/v3/signature_requests";
    private static final UUID CONTRAT = UUID.randomUUID();

    private final RestClient.Builder http = RestClient.builder();
    private final MockRestServiceServer yousign = MockRestServiceServer.bindTo(http).build();
    private final YousignClient client = new YousignClient(http,
            new YousignProprietes(true, URI.create("http://yousign/v3"), "cle", "secret", ""));

    @Test
    @DisplayName("Quatre appels dans l'ordre : créer, joindre le PDF, ajouter le signataire, activer")
    void demanderSignature() {
        // Given
        yousign.expect(requestTo(API)).andExpect(header("Authorization", "Bearer cle"))
                .andExpect(jsonPath("$.external_id").value(CONTRAT.toString())).andRespond(json("{\"id\":\"dem-1\"}"));
        yousign.expect(requestTo(API + "/dem-1/documents"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.MULTIPART_FORM_DATA))
                .andExpect(content().string(containsString("signable_document")))
                .andRespond(json("{\"id\":\"doc-1\",\"sha256\":\"abc\"}"));
        yousign.expect(requestTo(API + "/dem-1/signers")).andExpect(jsonPath("$.info.first_name").value("Claire"))
                .andExpect(jsonPath("$.fields[0].document_id").value("doc-1"))
                .andExpect(jsonPath("$.redirect_urls.success").value("http://app")).andRespond(json("{\"id\":\"sig-1\"}"));
        yousign.expect(requestTo(API + "/dem-1/activate"))
                .andRespond(json("{\"status\":\"ongoing\",\"signers\":[{\"signature_link\":\"http://lien\"}]}"));

        // When
        DemandeYousignDto resultat = demander();

        // Then
        assertThat(resultat).isEqualTo(new DemandeYousignDto("dem-1", "doc-1", "abc", "http://lien"));
        yousign.verify();
    }

    @Test
    @DisplayName("Yousign en panne, ou réponse incomplète : une erreur claire, traduite en 503")
    void panne() {
        // Given
        yousign.expect(requestTo(API)).andRespond(withServerError());
        yousign.expect(requestTo(API)).andRespond(json("{}"));

        // When / Then
        assertThatThrownBy(this::demander).isInstanceOf(ServiceIndisponibleException.class);
        assertThatThrownBy(this::demander).isInstanceOf(ServiceIndisponibleException.class);
    }

    private DemandeYousignDto demander() {
        return client.demanderSignature("Contrat", CONTRAT, Instant.now(), new byte[] {1},
                new YousignClient.Signataire("Claire", "Martin", "claire@example.com"), "http://app");
    }

    private static org.springframework.test.web.client.ResponseCreator json(String corps) {
        return withSuccess(corps, MediaType.APPLICATION_JSON);
    }
}
