package fr.novaria.iard.souscription;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import fr.novaria.iard.commun.dto.ContratCreeDto;
import fr.novaria.iard.commun.exception.ServiceIndisponibleException;
import fr.novaria.iard.commun.securite.PasserelleAuthenticationFilter;
import fr.novaria.iard.souscription.client.ContratClient;
import java.time.LocalDate;
import java.util.UUID;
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
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Parcours complet sur une vraie base PostgreSQL : devis, souscription, cloisonnement des accès. */
@Testcontainers
@AutoConfigureMockMvc
@SpringBootTest(properties = {"iard.demo=false", "iard.outbox.actif=false", "spring.kafka.listener.auto-startup=false",
        "spring.kafka.admin.auto-create=false"})
class SouscriptionIT {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17-alpine");

    private static final String RISQUE = """
            {"produit":"HABITATION","formule":"CONFORT","fractionnement":"MENSUEL","habitation":{
             "typeLogement":"APPARTEMENT","occupation":"LOCATAIRE","surface":%d,"codePostal":"69003",
             "capitalMobilier":12000,"alarme":false,"sinistres":0,"resiliePourNonPaiement":false}}""";

    @Autowired
    private MockMvc mvc;
    @Value("${iard.passerelle.secret}")
    private String secret;
    @MockitoBean
    private ContratClient contrats;

    @Test
    @DisplayName("Du devis à la création immédiate du contrat, même après une panne de contrat-service")
    void parcoursComplet() throws Exception {
        // When
        String devisId = lire(poster("/api/v1/devis", RISQUE.formatted(68), assure("claire")), "$.id");

        // Then
        // Le devis se retrouve dans la liste, avec ses réponses, et reste privé
        mvc.perform(get("/api/v1/devis").with(assure("claire"))).andExpect(jsonPath("$[0].statut").value("VALIDE"));
        mvc.perform(get("/api/v1/devis/{id}", devisId).with(assure("claire")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.devis.formule").value("CONFORT"))
                .andExpect(jsonPath("$.demande.habitation.surface").value(68));
        mvc.perform(get("/api/v1/devis/{id}", devisId).with(assure("karim"))).andExpect(status().isNotFound());

        // Given
        String souscription = """
                {"devisId":"%s","dateEffet":"%s","iban":"FR76 3000 6000 0112 3456 7890 189","conditionsAcceptees":true}"""
                .formatted(devisId, LocalDate.now());
        // contrat-service en panne : 503, et le devis n'est pas perdu
        UUID contratId = UUID.randomUUID();
        when(contrats.creer(any(), any())).thenThrow(new ServiceIndisponibleException("indisponible", null))
                .thenReturn(new ContratCreeDto(contratId, "CTR-1"));

        // When / Then
        mvc.perform(post("/api/v1/souscriptions").with(assure("claire")).contentType(MediaType.APPLICATION_JSON)
                .content(souscription)).andExpect(status().isServiceUnavailable());
        mvc.perform(get("/api/v1/devis").with(assure("claire"))).andExpect(jsonPath("$[0].statut").value("VALIDE"));

        // When / Then
        // Le service répond de nouveau : le contrat est créé dans la même requête
        assertThat(lire(poster("/api/v1/souscriptions", souscription, assure("claire")), "$.contratId"))
                .isEqualTo(contratId.toString());
        mvc.perform(get("/api/v1/devis").with(assure("claire"))).andExpect(jsonPath("$[0].statut").value("TRANSFORME"));

        // When / Then
        // Le même devis ne peut pas être utilisé deux fois
        mvc.perform(post("/api/v1/souscriptions").with(assure("claire")).contentType(MediaType.APPLICATION_JSON)
                        .content(souscription))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("DEVIS_DEJA_UTILISE"));
    }

    @Test
    @DisplayName("Sécurité : 401 si l'appel ne vient pas de Kong, 403 si le rôle est insuffisant")
    void securite() throws Exception {
        // When / Then
        mvc.perform(get("/api/v1/devis")).andExpect(status().isUnauthorized());
        // Identité inventée, envoyée directement au service
        mvc.perform(get("/api/v1/devis").header(PasserelleAuthenticationFilter.ID, "claire")
                .header(PasserelleAuthenticationFilter.ROLE, "assure")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/devis").with(role("sophie", "GESTIONNAIRE"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/souscriptions/formules").with(role("sophie", "GESTIONNAIRE")))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(6)));
    }

    @Test
    @DisplayName("Un visiteur sans compte simule un prix, mais ne peut pas enregistrer de devis")
    void simulationSansCompte() throws Exception {
        // When / Then
        mvc.perform(get("/api/v1/souscriptions/formules")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(6)));
        mvc.perform(post("/api/v1/souscriptions/tarifications").contentType(MediaType.APPLICATION_JSON)
                .content(RISQUE.formatted(68))).andExpect(status().isOk()).andExpect(jsonPath("$.primeTtc").isNumber());
        mvc.perform(post("/api/v1/devis").contentType(MediaType.APPLICATION_JSON).content(RISQUE.formatted(68)))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/souscriptions").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Erreurs au format Problem Details : 400 pour la saisie, 422 pour une règle de gestion")
    void erreurs() throws Exception {
        // When / Then : surface trop petite, erreur de saisie
        mvc.perform(post("/api/v1/devis").with(assure("claire")).contentType(MediaType.APPLICATION_JSON)
                        .content(RISQUE.formatted(4)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.champs['habitation.surface']").exists());

        // When / Then : surface trop grande, règle de gestion
        mvc.perform(post("/api/v1/devis").with(assure("claire")).contentType(MediaType.APPLICATION_JSON)
                        .content(RISQUE.formatted(400)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("SURFACE_HORS_CRITERES"));
    }

    private String poster(String url, String corps, RequestPostProcessor utilisateur) throws Exception {
        return mvc.perform(post(url).with(utilisateur).contentType(MediaType.APPLICATION_JSON).content(corps))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
    }

    private static String lire(String json, String chemin) {
        return JsonPath.read(json, chemin);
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
