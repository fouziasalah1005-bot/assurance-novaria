package fr.novaria.iard.indemnia;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import fr.novaria.iard.commun.dto.DecisionEvenement;
import fr.novaria.iard.commun.dto.DeclarationSinistre;
import fr.novaria.iard.commun.dto.Evenement;
import fr.novaria.iard.commun.dto.SinistreEvenement;
import fr.novaria.iard.commun.kafka.EvenementDeserializer;
import fr.novaria.iard.commun.kafka.LecteurEvenements;
import fr.novaria.iard.commun.kafka.Topics;
import fr.novaria.iard.commun.securite.PasserelleAuthenticationFilter;
import fr.novaria.iard.indemnia.repository.DossierRepository;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.ByteArrayDeserializer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;

/** Chaîne complète sur de vrais Kafka et PostgreSQL : déclaration reçue de Novaria, décision, réponse publiée. */
@Testcontainers
@SpringBootTest(properties = {"iard.kafka.repliques=1",
        "spring.kafka.properties.schema.registry.url=" + IndemniaIT.REGISTRE,
        "spring.kafka.properties.request.timeout.ms=" + IndemniaIT.REQUETE_MAX_MS,
        "spring.kafka.producer.properties.max.block.ms=60000"})
@AutoConfigureMockMvc
class IndemniaIT {

    /** Une connexion restée muette est abandonnée au bout de 5 s, puis rouverte avant la fin de l'attente du test. */
    static final String REQUETE_MAX_MS = "5000";
    /** Registre en mémoire de Confluent, partagé par le service et le test. */
    static final String REGISTRE = "mock://indemnia-it";
    private static final Duration ATTENTE = Duration.ofSeconds(60);
    private static final String DOSSIERS = "/api/v1/dossiers";

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17-alpine");
    @Container
    @ServiceConnection
    static final KafkaContainer KAFKA = new KafkaContainer("apache/kafka:4.3.2")
            .withEnv("KAFKA_HEAP_OPTS", "-Xms256m -Xmx384m");

    @Autowired
    private MockMvc mvc;
    @Autowired
    private KafkaTemplate<String, Object> kafka;
    @Autowired
    private DossierRepository dossiers;
    @Autowired
    private LecteurEvenements lecteur;
    @Autowired
    private ObjectMapper json;
    @Value("${iard.passerelle.secret}")
    private String secret;

    @Test
    @DisplayName("Sinistre déclaré dans Novaria, instruit dans Indemnia : chaque décision repart par Kafka")
    void chaineComplete() throws Exception {
        // Given : la même déclaration livrée deux fois
        UUID id = UUID.randomUUID();
        declarer(id, "SIN-2027-00001", declaration());
        declarer(id, "SIN-2027-00001", declaration());
        await().atMost(ATTENTE).until(() -> dossiers.existsById(id));
        mvc.perform(get(DOSSIERS + "/{id}", id).with(nadia())).andExpect(status().isOk())
                .andExpect(jsonPath("$.resume.statut").value("DECLARE"))
                .andExpect(jsonPath("$.analyse").value("Garantie acquise"))
                .andExpect(jsonPath("$.etapes", hasSize(1)));

        // When
        decider(id, "{\"statut\":\"EN_INSTRUCTION\"}").andExpect(status().isCreated());
        decider(id, "{\"statut\":\"REFUSE\"}").andExpect(status().isUnprocessableEntity());
        decider(id, "{\"statut\":\"ACCEPTE\",\"commentaire\":\"Facture conforme\",\"montantExpertise\":640,\"vetuste\":10}")
                .andExpect(status().isCreated()).andExpect(jsonPath("$.resume.montantIndemnise").value(326));

        // Then : la décision refusée n'a rien publié, les deux autres sont dans l'ordre
        List<DecisionEvenement> decisions = decisionsPubliees(id, 2);
        assertThat(decisions).extracting(DecisionEvenement::statut).containsExactly("EN_INSTRUCTION", "ACCEPTE");
        assertThat(decisions.getLast()).satisfies(d -> {
            assertThat(d.gestionnaire()).isEqualTo("Nadia Benali");
            assertThat(d.commentaire()).isEqualTo("Facture conforme");
            assertThat(d.vetuste()).isEqualTo(10);
            assertThat(d.montantIndemnise()).isEqualByComparingTo("326.00");
        });
        mvc.perform(get(DOSSIERS).param("texte", "00001").param("statut", "ACCEPTE").with(nadia()))
                .andExpect(jsonPath("$.content", hasSize(1)));
        mvc.perform(get(DOSSIERS + "/indicateurs").with(nadia()))
                .andExpect(jsonPath("$[0].statut").value("ACCEPTE")).andExpect(jsonPath("$[0].indemnites").value(326));
    }

    @Test
    @DisplayName("Une déclaration sans le détail des faits est ignorée et ne bloque pas les suivantes")
    void declarationIncomplete() {
        // Given : même clé, donc même partition
        UUID ancien = UUID.randomUUID();
        UUID suivant = UUID.randomUUID();

        // When
        envoyer(ancien, ancien, "SIN-2026-00098", null);
        envoyer(ancien, suivant, "SIN-2026-00099", declaration());

        // Then
        await().atMost(ATTENTE).until(() -> dossiers.existsById(suivant));
        assertThat(dossiers.existsById(ancien)).isFalse();
    }

    @Test
    @DisplayName("Réservé aux gestionnaires de sinistres : 401 sans compte, 403 pour un assuré ou un gestionnaire Novaria")
    void securite() throws Exception {
        // When / Then
        mvc.perform(get(DOSSIERS)).andExpect(status().isUnauthorized());
        mvc.perform(get(DOSSIERS).with(role("claire", "assure"))).andExpect(status().isForbidden());
        mvc.perform(get(DOSSIERS).with(role("sophie", "gestionnaire"))).andExpect(status().isForbidden());
        mvc.perform(get(DOSSIERS + "/{id}", UUID.randomUUID()).with(nadia())).andExpect(status().isNotFound());
    }

    private void declarer(UUID id, String numero, DeclarationSinistre declaration) {
        envoyer(id, id, numero, declaration);
    }

    private void envoyer(UUID cle, UUID id, String numero, DeclarationSinistre declaration) {
        kafka.send(Topics.SINISTRES, cle.toString(), new Evenement(UUID.randomUUID(), "SINISTRE_DECLARE", cle.toString(),
                Instant.now(), null, json.valueToTree(new SinistreEvenement(id, numero, "CTR-IT", "claire",
                        "Claire Martin", "Bris de glace", "DECLARE", true, null, "", declaration))));
    }

    private static DeclarationSinistre declaration() {
        LocalDate jour = LocalDate.now();
        return new DeclarationSinistre(jour, jour, "Lyon", "Pare-brise fissuré par un gravillon", new BigDecimal("640"),
                new BigDecimal("250"), false, "Garantie acquise");
    }

    private ResultActions decider(UUID id, String corps) throws Exception {
        return mvc.perform(post(DOSSIERS + "/{id}/decisions", id).with(nadia())
                .contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    private List<DecisionEvenement> decisionsPubliees(UUID id, int nombre) {
        List<DecisionEvenement> recues = new ArrayList<>();
        try (var avro = new EvenementDeserializer(); var consommateur = new KafkaConsumer<String, byte[]>(Map.of(
                "bootstrap.servers", KAFKA.getBootstrapServers(), "group.id", "test", "auto.offset.reset", "earliest",
                "request.timeout.ms", REQUETE_MAX_MS),
                new StringDeserializer(), new ByteArrayDeserializer())) {
            avro.configure(Map.of("schema.registry.url", REGISTRE), false);
            consommateur.subscribe(List.of(Topics.DECISIONS));
            await().atMost(ATTENTE).until(() -> {
                consommateur.poll(Duration.ofMillis(500)).forEach(m -> {
                    if (id.toString().equals(m.key())) {
                        recues.add(lecteur.donnees(avro.deserialize(m.topic(), m.value()), DecisionEvenement.class));
                    }
                });
                return recues.size() >= nombre;
            });
        }
        return recues;
    }

    private RequestPostProcessor nadia() {
        return role("Nadia+Benali", "gestionnaire_sinistre");
    }

    /** Mêmes en-têtes que ceux ajoutés par Kong après vérification du jeton. */
    private RequestPostProcessor role(String nom, String role) {
        return requete -> {
            requete.addHeader(PasserelleAuthenticationFilter.SECRET, secret);
            requete.addHeader(PasserelleAuthenticationFilter.ID, nom);
            requete.addHeader(PasserelleAuthenticationFilter.NOM, nom);
            requete.addHeader(PasserelleAuthenticationFilter.ROLE, role);
            return requete;
        };
    }
}
