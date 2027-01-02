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
import fr.novaria.iard.contrat.entity.Contrat;
import fr.novaria.iard.contrat.enums.StatutContrat;
import fr.novaria.iard.contrat.repository.ContratRepository;
import fr.novaria.iard.contrat.service.ContratService;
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
    @Autowired
    private ContratRepository contrats;
    @Autowired
    private ContratService service;

    @Test
    @DisplayName("De la création du contrat à sa signature, avec publication de l'évènement CONTRAT_SOUSCRIT")
    void parcoursComplet() throws Exception {
        // Given
        String demande = """
                {"devisId":"%s","produit":"HABITATION","formule":"CONFORT","libelleFormule":"Confort",
                 "garanties":["VOL","INCENDIE"],"franchise":200,"fractionnement":"MENSUEL","objetAssure":"Appartement",
                 "primeTtc":245.64,"montantEcheance":20.47,"ibanFin":"0189","dateEffet":"%s"}"""
                .formatted(UUID.randomUUID(), LocalDate.now());

        // When : la demande est envoyée deux fois
        String contratId = JsonPath.read(creer(demande), "$.id");
        long messages = outbox.count();

        // Then
        assertThat(creer(demande)).as("second appel pour le même devis : même contrat").contains(contratId);
        assertThat(outbox.count()).as("pas de second code envoyé").isEqualTo(messages);

        // Given : le code reçu par l'assurée
        Matcher code = Pattern.compile("Code de signature : (\\d{6})").matcher(dernierMessage().getContenu());
        assertThat(code.find()).isTrue();

        // When
        mvc.perform(post("/api/v1/contrats/{id}/signatures", contratId).with(assure("claire"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"code\":\"" + code.group(1) + "\"}"))
                // Then
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("ACTIF"))
                .andExpect(jsonPath("$.libelleFormule").value("Confort"))
                .andExpect(jsonPath("$.garanties", hasSize(2)))
                .andExpect(jsonPath("$.ibanFin").value("0189"))
                .andExpect(jsonPath("$.renonciationPossible").value(true));
        assertThat(dernierMessage().getContenu()).contains("CONTRAT_SOUSCRIT");

        // When : avenant, reçu deux fois
        String avenant = """
                {"avenantId":"%s","formule":"INTEGRAL","libelleFormule":"Intégral","garanties":["VOL","INCENDIE","ASSISTANCE"],
                 "franchise":100,"objetAssure":"Maison","primeTtc":480.00,"montantEcheance":40.00}"""
                .formatted(UUID.randomUUID());
        for (int envoi = 0; envoi < 2; envoi++) {
            mvc.perform(post("/api/v1/contrats/{id}/avenants", contratId).with(role("claire", "ASSURE,SERVICE"))
                            .contentType(MediaType.APPLICATION_JSON).content(avenant))
                    // Then
                    .andExpect(status().isCreated()).andExpect(jsonPath("$.numero").value(org.hamcrest.Matchers.endsWith("-A1")));
        }
        assertThat(dernierMessage().getContenu()).contains("CONTRAT_MODIFIE");
        mvc.perform(get("/api/v1/contrats/{id}", contratId).with(assure("claire")))
                .andExpect(jsonPath("$.montantEcheance").value(40.00)).andExpect(jsonPath("$.garanties", hasSize(3)));
        mvc.perform(get("/api/v1/contrats/{id}/avenants", contratId).with(assure("claire")))
                .andExpect(jsonPath("$", hasSize(1))).andExpect(jsonPath("$[0].ancienneFormule").value("Confort"));
        mvc.perform(get("/api/v1/contrats/{id}/avenants", contratId).with(assure("karim"))).andExpect(status().isNotFound());

        // When / Then
        // Un autre assuré ne voit pas ce contrat ; un gestionnaire, si
        mvc.perform(get("/api/v1/contrats/{id}", contratId).with(assure("karim"))).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/contrats").with(assure("karim"))).andExpect(jsonPath("$.content", hasSize(0)));
        mvc.perform(get("/api/v1/contrats/{id}", contratId).with(role("sophie", "GESTIONNAIRE")))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Sécurité : 401 si l'appel ne vient pas de Kong, 403 si le rôle est insuffisant")
    void securite() throws Exception {
        // When / Then
        mvc.perform(get("/api/v1/contrats")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/contrats").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        // Un assuré ne crée pas de contrat lui-même : seul souscription-service a le rôle « service »
        mvc.perform(post("/api/v1/contrats").with(assure("claire")).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        // Identité inventée, envoyée directement au service
        mvc.perform(get("/api/v1/contrats").header(PasserelleAuthenticationFilter.ID, "sophie")
                .header(PasserelleAuthenticationFilter.ROLE, "gestionnaire")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/contrats").with(role("sans-role", ""))).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/contrats/indicateurs").with(assure("claire"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/contrats/indicateurs").with(role("sophie", "GESTIONNAIRE"))).andExpect(status().isOk());
    }

    @Test
    @DisplayName("Recherche, indicateurs, nouveau code puis clôture automatique à la date de fin")
    void vieDuContrat() throws Exception {
        // Given
        String demande = """
                {"devisId":"%s","produit":"AUTO","formule":"TIERS","libelleFormule":"Au tiers",
                 "garanties":["RESPONSABILITE_CIVILE"],"franchise":300,"fractionnement":"ANNUEL","objetAssure":"Clio bleue",
                 "primeTtc":480.00,"montantEcheance":480.00,"ibanFin":"0189","dateEffet":"%s"}"""
                .formatted(UUID.randomUUID(), LocalDate.now());
        UUID id = UUID.fromString(JsonPath.read(creer(demande), "$.id"));

        // When / Then
        // La recherche ignore la casse et combine les filtres
        mvc.perform(get("/api/v1/contrats").param("texte", " CLIO ").param("produit", "AUTO")
                        .param("statut", "EN_ATTENTE_SIGNATURE").with(role("sophie", "GESTIONNAIRE")))
                .andExpect(jsonPath("$.content", hasSize(1))).andExpect(jsonPath("$.content[0].id").value(id.toString()));
        mvc.perform(get("/api/v1/contrats").param("texte", "clio").param("produit", "HABITATION")
                .with(role("sophie", "GESTIONNAIRE"))).andExpect(jsonPath("$.content", hasSize(0)));
        mvc.perform(get("/api/v1/contrats/indicateurs").with(role("sophie", "GESTIONNAIRE")))
                .andExpect(jsonPath("$[?(@.produit == 'AUTO')].nombre").value(1));

        // When / Then : nouveau code, puis renonciation avant signature
        mvc.perform(post("/api/v1/contrats/{id}/codes-signature", id).with(assure("claire"))).andExpect(status().isAccepted());
        assertThat(dernierMessage().getContenu()).contains("CODE_SIGNATURE");
        mvc.perform(post("/api/v1/contrats/{id}/renonciations", id).with(assure("claire")))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("RENONCIATION_IMPOSSIBLE"));

        // Given
        // Résiliation programmée arrivée à échéance : le traitement quotidien clôt le contrat
        Contrat contrat = contrats.findById(id).orElseThrow();
        contrat.setStatut(StatutContrat.ACTIF);
        contrat.setDateFin(LocalDate.now().minusDays(1));
        contrats.save(contrat);

        // When
        service.cloturerContratsEchus();

        // Then
        assertThat(contrats.findById(id).orElseThrow().getStatut()).isEqualTo(StatutContrat.RESILIE);
        assertThat(dernierMessage().getContenu()).contains("CONTRAT_CLOTURE");
    }

    private String creer(String demande) throws Exception {
        return mvc.perform(post("/api/v1/contrats").with(role("claire", "ASSURE,SERVICE")).contentType(MediaType.APPLICATION_JSON)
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
