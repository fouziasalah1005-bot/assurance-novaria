package fr.novaria.iard.communication;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import fr.novaria.iard.commun.dto.DemandeNotification;
import fr.novaria.iard.commun.dto.Evenement;
import fr.novaria.iard.commun.dto.SinistreEvenement;
import fr.novaria.iard.commun.kafka.Topics;
import fr.novaria.iard.commun.securite.PasserelleAuthenticationFilter;
import fr.novaria.iard.communication.dto.MessageRecuDto;
import fr.novaria.iard.communication.service.EvenementService;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** De l'évènement reçu à la notification lue, sur une vraie base PostgreSQL. */
@Testcontainers
@AutoConfigureMockMvc
@SpringBootTest(properties = {"iard.demo=false", "iard.outbox.actif=false", "spring.kafka.listener.auto-startup=false",
        "spring.kafka.admin.auto-create=false"})
class CommunicationIT {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17-alpine");

    private static final String NOTIFICATIONS = "/api/communication/notifications";
    private static final String JOURNAL = "/api/communication/evenements";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper json;
    @Autowired
    private EvenementService evenements;
    @Value("${iard.passerelle.secret}")
    private String secret;

    @Test
    @DisplayName("Un sinistre livré deux fois : une notification chacun, puis lecture et réponse du chatbot")
    void sinistreDeclare() throws Exception {
        // Given
        MessageRecuDto message = message(Topics.SINISTRES, "SINISTRE_DECLARE", new SinistreEvenement(UUID.randomUUID(),
                "SIN-2026-00077", "CTR-1", "claire", "Claire Martin", "Vol", "DECLARE", true, null, null));

        // When : Kafka livre le message deux fois
        evenements.traiterSinistre(message);
        evenements.traiterSinistre(message);

        // Then
        mvc.perform(get(NOTIFICATIONS).with(assure("claire")))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].titre").value("Déclaration SIN-2026-00077 reçue"))
                .andExpect(jsonPath("$[0].lue").value(false));
        mvc.perform(get(NOTIFICATIONS).with(gestionnaire())).andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(get(NOTIFICATIONS).with(assure("karim"))).andExpect(jsonPath("$", hasSize(0)));

        // When
        // Claire lit les siennes ; celles des gestionnaires restent non lues
        mvc.perform(post(NOTIFICATIONS + "/lecture").with(assure("claire"))).andExpect(status().isNoContent());

        // Then
        mvc.perform(get(NOTIFICATIONS).with(assure("claire"))).andExpect(jsonPath("$[0].lue").value(true));
        mvc.perform(get(NOTIFICATIONS).with(gestionnaire())).andExpect(jsonPath("$[0].lue").value(false));

        // When / Then : questions au chatbot
        demander("Où en est SIN-2026-00077 ?", assure("claire")).andExpect(jsonPath("$.intention").value("DOSSIER"))
                .andExpect(jsonPath("$.texte", containsString("en attente d'un gestionnaire")));
        demander("Où en est mon sinistre ?", assure("claire"))
                .andExpect(jsonPath("$.texte", containsString("SIN-2026-00077")));
        demander("Où en est SIN-2026-00077 ?", assure("karim"))
                .andExpect(jsonPath("$.intention").value("DOSSIER_INTROUVABLE"));
    }

    @Test
    @DisplayName("Le journal est réservé aux gestionnaires, filtré par topic, et masque le code de signature")
    void journal() throws Exception {
        // Given
        evenements.traiterDemande(message(Topics.NOTIFICATIONS, "CODE_SIGNATURE",
                new DemandeNotification("paul", "Code de signature : 482913", "Saisissez ce code.", "/contrats/1")));

        // When / Then
        mvc.perform(get(JOURNAL).with(assure("paul"))).andExpect(status().isForbidden());
        mvc.perform(get(JOURNAL).param("topic", Topics.NOTIFICATIONS).with(gestionnaire()))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].type").value("CODE_SIGNATURE"))
                .andExpect(jsonPath("$[0].donnees.contenu").value("masqué (code confidentiel)"));
        mvc.perform(get(JOURNAL).param("topic", Topics.CONTRATS).with(gestionnaire()))
                .andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(get(JOURNAL).param("limite", "0").with(gestionnaire()))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    @DisplayName("401 sans passer par Kong, 400 pour une question vide")
    void acces() throws Exception {
        // When / Then
        mvc.perform(get(NOTIFICATIONS)).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/communication/chatbot").with(assure("claire")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"question\":\" \"}")).andExpect(status().isBadRequest());
    }

    private ResultActions demander(String question, RequestPostProcessor utilisateur) throws Exception {
        return mvc.perform(post("/api/communication/chatbot").with(utilisateur).contentType(MediaType.APPLICATION_JSON)
                .content("{\"question\":\"" + question + "\"}")).andExpect(status().isOk());
    }

    private MessageRecuDto message(String topic, String type, Object donnees) {
        return new MessageRecuDto(topic, 0, 1,
                new Evenement(UUID.randomUUID(), type, "cle", Instant.now(), "corr-1", json.valueToTree(donnees)));
    }

    private RequestPostProcessor assure(String id) {
        return role(id, "assure");
    }

    private RequestPostProcessor gestionnaire() {
        return role("sophie", "gestionnaire");
    }

    /** Mêmes en-têtes que ceux ajoutés par Kong après vérification du jeton. */
    private RequestPostProcessor role(String id, String role) {
        return requete -> {
            requete.addHeader(PasserelleAuthenticationFilter.SECRET, secret);
            requete.addHeader(PasserelleAuthenticationFilter.ID, id);
            requete.addHeader(PasserelleAuthenticationFilter.NOM, id);
            requete.addHeader(PasserelleAuthenticationFilter.ROLE, role);
            return requete;
        };
    }
}
