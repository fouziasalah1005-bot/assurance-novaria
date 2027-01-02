package fr.novaria.iard.contrat;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import fr.novaria.iard.commun.repository.MessageSortantRepository;
import fr.novaria.iard.commun.securite.PasserelleAuthenticationFilter;
import fr.novaria.iard.contrat.client.YousignClient;
import fr.novaria.iard.contrat.dto.DemandeYousignDto;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.util.HexFormat;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Signature par Yousign sur une vraie base : demande, webhook contrôlé, activation, document signé. */
@Testcontainers
@AutoConfigureMockMvc
@SpringBootTest(properties = {"iard.demo=false", "iard.outbox.actif=false", "spring.kafka.listener.auto-startup=false",
        "spring.kafka.admin.auto-create=false", "iard.yousign.actif=true", "iard.yousign.cle-api=cle-de-test",
        "iard.yousign.secret-webhook=secret-de-test"})
class YousignIT {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17-alpine");

    @Autowired
    private MockMvc mvc;
    @Value("${iard.passerelle.secret}")
    private String secret;
    @Autowired
    private MessageSortantRepository outbox;
    @MockitoBean
    private YousignClient yousign;

    @Test
    @DisplayName("Seul un webhook authentique active le contrat, une seule fois")
    void parcoursComplet() throws Exception {
        // Given : un contrat créé, sans code de signature envoyé
        String contratId = JsonPath.read(mvc.perform(post("/api/v1/contrats").with(role("claire", "assure,service"))
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"devisId":"%s","produit":"HABITATION","formule":"CONFORT","libelleFormule":"Confort",
                                 "garanties":["VOL"],"franchise":200,"fractionnement":"MENSUEL","objetAssure":"Appartement",
                                 "primeTtc":245.64,"montantEcheance":20.47,"ibanFin":"0189","dateEffet":"%s"}"""
                                .formatted(UUID.randomUUID(), LocalDate.now())))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");
        assertThat(outbox.count()).isZero();
        when(yousign.demanderSignature(any(), any(), any(), any(), any(), any())).thenAnswer(appel ->
                new DemandeYousignDto("dem-1", "doc-1", sha256(appel.getArgument(3)), "http://yousign/signer/1"));
        when(yousign.telecharger("dem-1", "doc-1")).thenReturn("%PDF-signé".getBytes(StandardCharsets.UTF_8));

        // When / Then : le code à 6 chiffres ne permet pas de contourner Yousign
        mvc.perform(post("/api/v1/contrats/{id}/codes-signature", contratId).with(claire()))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("SIGNATURE_YOUSIGN"));

        // When / Then : lien de signature, pour la bonne assurée seulement
        mvc.perform(post("/api/v1/contrats/{id}/demandes-signature", contratId).with(role("karim", "assure")))
                .andExpect(status().isNotFound());
        mvc.perform(post("/api/v1/contrats/{id}/demandes-signature", contratId).with(claire()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.lien").value("http://yousign/signer/1"));

        // When / Then : un webhook sans signature valable est refusé, et rien ne change
        String done = """
                {"event_id":"e1","event_name":"signature_request.done","data":{"signature_request":{"id":"dem-1"}}}""";
        webhook(done, "sha256=00").andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/contrats/{id}", contratId).with(claire()))
                .andExpect(jsonPath("$.statut").value("EN_ATTENTE_SIGNATURE"));
        mvc.perform(get("/api/v1/contrats/{id}/documents-signes", contratId).with(claire())).andExpect(status().isNotFound());

        // When : le vrai webhook, livré deux fois
        webhook(done, hmac(done)).andExpect(status().isNoContent());
        webhook(done, hmac(done)).andExpect(status().isNoContent());

        // Then
        mvc.perform(get("/api/v1/contrats/{id}", contratId).with(claire()))
                .andExpect(jsonPath("$.statut").value("ACTIF")).andExpect(jsonPath("$.documentSigne").value(true));
        assertThat(outbox.count()).as("un seul CONTRAT_SOUSCRIT").isEqualTo(1);
        mvc.perform(get("/api/v1/contrats/{id}/documents-signes", contratId).with(claire()))
                .andExpect(status().isOk()).andExpect(content().contentType(MediaType.APPLICATION_PDF));
    }

    private ResultActions webhook(String corps, String signature) throws Exception {
        return mvc.perform(post("/api/v1/contrats/webhooks/yousign").contentType(MediaType.APPLICATION_JSON).content(corps)
                .header("X-Yousign-Signature-256", signature));
    }

    private static String hmac(String corps) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec("secret-de-test".getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return "sha256=" + HexFormat.of().formatHex(mac.doFinal(corps.getBytes(StandardCharsets.UTF_8)));
    }

    private static String sha256(byte[] contenu) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(contenu));
    }

    private RequestPostProcessor claire() {
        return role("claire", "assure");
    }

    private RequestPostProcessor role(String id, String role) {
        return requete -> {
            requete.addHeader(PasserelleAuthenticationFilter.SECRET, secret);
            requete.addHeader(PasserelleAuthenticationFilter.ID, id);
            requete.addHeader(PasserelleAuthenticationFilter.NOM, "Claire+Martin");
            requete.addHeader(PasserelleAuthenticationFilter.EMAIL, id + "%40example.com");
            requete.addHeader(PasserelleAuthenticationFilter.ROLE, role);
            return requete;
        };
    }
}
