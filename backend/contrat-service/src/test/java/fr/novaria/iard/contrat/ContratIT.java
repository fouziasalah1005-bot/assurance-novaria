package fr.novaria.iard.contrat;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import fr.novaria.iard.commun.entity.MessageSortant;
import fr.novaria.iard.commun.repository.MessageSortantRepository;
import fr.novaria.iard.commun.securite.PasserelleAuthenticationFilter;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Parcours complet sur une vraie base PostgreSQL : création, signature, cloisonnement des accès. */
@Testcontainers
@AutoConfigureMockMvc
@SpringBootTest(properties = {"iard.demo=false", "iard.outbox.actif=false", "spring.kafka.listener.auto-startup=false",
        "spring.kafka.admin.auto-create=false"})
class ContratIT {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17-alpine");

    @Autowired
    private MockMvc mvc;
    @Value("${iard.passerelle.secret}")
    private String secret;
    @Autowired
    private MessageSortantRepository outbox;

    @Test
    @DisplayName("De la création du contrat à sa signature, avec publication de l'évènement CONTRAT_SOUSCRIT")
    void parcoursComplet() throws Exception {
        String demande = """
                {"devisId":"%s","produit":"HABITATION","formule":"CONFORT","libelleFormule":"Confort",
                 "garanties":["VOL","INCENDIE"],"franchise":200,"fractionnement":"MENSUEL","objetAssure":"Appartement",
                 "primeTtc":245.64,"montantEcheance":20.47,"ibanFin":"0189","dateEffet":"%s"}"""
                .formatted(UUID.randomUUID(), LocalDate.now());
        String contratId = JsonPath.read(creer(demande), "$.id");
        long messages = outbox.count();
        assertThat(creer(demande)).as("second appel pour le même devis : même contrat").contains(contratId);
        assertThat(outbox.count()).as("pas de second code envoyé").isEqualTo(messages);

        Matcher code = Pattern.compile("Code de signature : (\\d{6})").matcher(dernierMessage().getContenu());
        assertThat(code.find()).isTrue();
        mvc.perform(post("/api/contrats/{id}/signature", contratId).with(assure("claire"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"code\":\"" + code.group(1) + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("ACTIF"))
                .andExpect(jsonPath("$.libelleFormule").value("Confort"))
                .andExpect(jsonPath("$.garanties", hasSize(2)))
                .andExpect(jsonPath("$.ibanFin").value("0189"))
                .andExpect(jsonPath("$.renonciationPossible").value(true));
        assertThat(dernierMessage().getContenu()).contains("CONTRAT_SOUSCRIT");

        // Un autre assuré ne voit pas ce contrat ; un gestionnaire, si
        mvc.perform(get("/api/contrats/{id}", contratId).with(assure("karim"))).andExpect(status().isNotFound());
        mvc.perform(get("/api/contrats").with(assure("karim"))).andExpect(jsonPath("$.content", hasSize(0)));
        mvc.perform(get("/api/contrats/{id}", contratId).with(role("sophie", "GESTIONNAIRE")))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Sécurité : 401 si l'appel ne vient pas de Kong, 403 si le rôle est insuffisant")
    void securite() throws Exception {
        mvc.perform(get("/api/contrats")).andExpect(status().isUnauthorized());
        mvc.perform(post("/interne/contrats").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        // Identité inventée, envoyée directement au service
        mvc.perform(get("/api/contrats").header(PasserelleAuthenticationFilter.ID, "sophie")
                .header(PasserelleAuthenticationFilter.ROLE, "gestionnaire")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/contrats").with(role("sans-role", ""))).andExpect(status().isForbidden());
        mvc.perform(get("/api/contrats/indicateurs").with(assure("claire"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/contrats/indicateurs").with(role("sophie", "GESTIONNAIRE"))).andExpect(status().isOk());
    }

    private String creer(String demande) throws Exception {
        return mvc.perform(post("/interne/contrats").with(assure("claire")).contentType(MediaType.APPLICATION_JSON)
                        .content(demande))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
    }

    private MessageSortant dernierMessage() {
        List<MessageSortant> messages = outbox.findTop200ByOrderById();
        return messages.getLast();
    }

    private RequestPostProcessor assure(String id) {
        return role(id, "ASSURE");
    }

    /** Mêmes en-têtes que ceux ajoutés par Kong après vérification du jeton. */
    private RequestPostProcessor role(String id, String role) {
        return requete -> {
            requete.addHeader(PasserelleAuthenticationFilter.SECRET, secret);
            requete.addHeader(PasserelleAuthenticationFilter.ID, id);
            requete.addHeader(PasserelleAuthenticationFilter.NOM, id);
            requete.addHeader(PasserelleAuthenticationFilter.ROLE, role.toLowerCase());
            return requete;
        };
    }
}
