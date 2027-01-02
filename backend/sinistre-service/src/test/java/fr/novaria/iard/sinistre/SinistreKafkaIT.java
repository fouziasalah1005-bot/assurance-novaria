package fr.novaria.iard.sinistre;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.fasterxml.jackson.databind.ObjectMapper;
import fr.novaria.iard.commun.dto.ContratEvenement;
import fr.novaria.iard.commun.dto.DecisionEvenement;
import fr.novaria.iard.commun.dto.Evenement;
import fr.novaria.iard.commun.kafka.EvenementDeserializer;
import fr.novaria.iard.commun.kafka.Topics;
import fr.novaria.iard.commun.securite.Utilisateur;
import fr.novaria.iard.sinistre.dto.DemandeDeclarationDto;
import fr.novaria.iard.sinistre.dto.EtapeSinistreDto;
import fr.novaria.iard.sinistre.dto.SinistreDetailDto;
import fr.novaria.iard.sinistre.enums.StatutSinistre;
import fr.novaria.iard.sinistre.enums.TypeSinistre;
import fr.novaria.iard.sinistre.repository.ContratProjeteRepository;
import fr.novaria.iard.sinistre.service.SinistreService;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.ByteArrayDeserializer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.kafka.core.KafkaTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;

/** Vérifie la chaîne asynchrone sur de vrais Kafka et PostgreSQL. */
@Testcontainers
@SpringBootTest(properties = {"iard.demo=false", "iard.kafka.repliques=1",
        "spring.kafka.properties.schema.registry.url=" + SinistreKafkaIT.REGISTRE,
        "spring.kafka.properties.request.timeout.ms=" + SinistreKafkaIT.REQUETE_MAX_MS,
        "spring.kafka.producer.properties.max.block.ms=60000"})
class SinistreKafkaIT {

    /** Une connexion restée muette est abandonnée au bout de 5 s, puis rouverte avant la fin de l'attente du test. */
    static final String REQUETE_MAX_MS = "5000";
    /** Registre en mémoire de Confluent, partagé par le service et le test. */
    static final String REGISTRE = "mock://sinistre-it";
    private static final Duration ATTENTE = Duration.ofSeconds(60);

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17-alpine");
    @Container
    @ServiceConnection
    static final KafkaContainer KAFKA = new KafkaContainer("apache/kafka:4.3.2")
            .withEnv("KAFKA_HEAP_OPTS", "-Xms256m -Xmx384m");

    @Autowired
    private KafkaTemplate<String, Object> kafka;
    @Autowired
    private ContratProjeteRepository contrats;
    @Autowired
    private SinistreService service;
    @Autowired
    private ObjectMapper json;

    @Test
    @DisplayName("Suspension puis paiement reçus par Kafka : le sinistre survenu entre les deux reste non garanti")
    void sinistrePendantUneSuspensionPassee() {
        // Given : un contrat suspendu, puis payé
        UUID id = UUID.randomUUID();
        LocalDate jour = LocalDate.now();
        envoyer("CONTRAT_SUSPENDU", contrat(id, jour.minusDays(5)), Instant.now().minusSeconds(60));
        envoyer("CONTRAT_REACTIVE", contrat(id, null), Instant.now());
        await().atMost(ATTENTE).until(() -> contrats.findById(id)
                .filter(c -> c.getSuspenduDepuis() == null).isPresent());

        // When / Then
        assertThat(declarer(id, jour.minusDays(2)).resume().garantieAcquise()).isFalse();
        assertThat(declarer(id, jour.minusDays(8)).resume().garantieAcquise()).isTrue();
    }

    @Test
    @DisplayName("Avenant reçu par Kafka : un sinistre antérieur garde les anciennes garanties et l'ancienne franchise")
    void sinistreAvantUnAvenant() {
        // Given : le bris de glace est ajouté par un avenant il y a 3 jours
        UUID id = UUID.randomUUID();
        Instant avenant = Instant.now().minus(Duration.ofDays(3));
        LocalDate jourAvenant = LocalDate.ofInstant(avenant, ZoneId.of("Europe/Paris"));
        ContratEvenement apres = contrat(id, null);
        envoyer("CONTRAT_SOUSCRIT", new ContratEvenement(id, "CTR-IT", "claire", "Claire", "AUTO", "TIERS", "Clio",
                Set.of("ASSISTANCE"), new BigDecimal("300"), "ANNUEL", BigDecimal.TEN, apres.dateEffet(), null, null,
                "ACTIF", null), avenant.minusSeconds(3600));
        envoyer("CONTRAT_MODIFIE", apres, avenant);
        await().atMost(ATTENTE).until(() -> contrats.findById(id)
                .filter(c -> c.getGaranties().equals("BRIS_DE_GLACE")).isPresent());

        // When
        SinistreDetailDto leJourMeme = declarer(id, jourAvenant);
        SinistreDetailDto leLendemain = declarer(id, jourAvenant.plusDays(1));

        // Then
        assertThat(leJourMeme.resume().garantieAcquise()).isFalse();
        assertThat(leJourMeme.franchise()).isEqualByComparingTo("300");
        assertThat(leLendemain.resume().garantieAcquise()).isTrue();
        assertThat(leLendemain.franchise()).isEqualByComparingTo("10");
    }

    @Test
    @DisplayName("Décisions reçues d'Indemnia : le dossier de l'assuré est à jour, un doublon ne change rien")
    void decisionsDIndemnia() {
        // Given : un sinistre déclaré
        UUID contratId = UUID.randomUUID();
        envoyer("CONTRAT_SOUSCRIT", contrat(contratId, null), Instant.now());
        await().atMost(ATTENTE).until(() -> contrats.existsById(contratId));
        UUID id = declarer(contratId, LocalDate.now()).resume().id();

        // When : prise en charge reçue deux fois, puis acceptation
        decision(id, "EN_INSTRUCTION", null);
        decision(id, "EN_INSTRUCTION", null);
        decision(id, "ACCEPTE", new BigDecimal("326.00"));

        // Then
        Utilisateur claire = new Utilisateur("claire", "Claire", "", false);
        await().atMost(ATTENTE).until(() -> service.consulter(id, claire).resume().statut() == StatutSinistre.ACCEPTE);
        SinistreDetailDto dossier = service.consulter(id, claire);
        assertThat(dossier.resume().montantIndemnise()).isEqualByComparingTo("326.00");
        assertThat(dossier.etapes()).extracting(EtapeSinistreDto::statut)
                .containsExactly(StatutSinistre.DECLARE, StatutSinistre.EN_INSTRUCTION, StatutSinistre.ACCEPTE);
        assertThat(dossier.etapes().getLast().auteur()).isEqualTo("Nadia Benali");
    }

    private void decision(UUID id, String statut, BigDecimal indemnite) {
        kafka.send(Topics.DECISIONS, id.toString(), new Evenement(UUID.randomUUID(), "DOSSIER_" + statut, id.toString(),
                Instant.now(), null, json.valueToTree(new DecisionEvenement(id, "SIN-IT", statut, "Nadia Benali", "",
                        indemnite, null, indemnite))));
    }

    private void envoyer(String type, ContratEvenement contrat, Instant date) {
        String cle = contrat.contratId().toString();
        kafka.send(Topics.CONTRATS, cle,
                new Evenement(UUID.randomUUID(), type, cle, date, null, json.valueToTree(contrat)));
    }

    private SinistreDetailDto declarer(UUID contratId, LocalDate survenance) {
        return service.declarer(new DemandeDeclarationDto(contratId, TypeSinistre.BRIS_DE_GLACE, survenance, "Lyon",
                "Pare-brise fissuré par un gravillon", BigDecimal.TEN), new Utilisateur("claire", "Claire", "", false));
    }

    private static ContratEvenement contrat(UUID id, LocalDate suspenduDepuis) {
        return new ContratEvenement(id, "CTR-IT", "claire", "Claire", "AUTO", "TOUS_RISQUES", "Clio",
                Set.of("BRIS_DE_GLACE"), BigDecimal.TEN, "ANNUEL", BigDecimal.TEN, LocalDate.now().minusDays(30), null,
                suspenduDepuis, suspenduDepuis == null ? "ACTIF" : "SUSPENDU", null);
    }

    @Test
    @DisplayName("Contrat reçu par Kafka, puis déclaration publiée ; un message illisible part en DLT")
    void chaineComplete() {
        // Given
        UUID contratId = UUID.randomUUID();

        // When : un message illisible, puis un message valide
        kafka.send(Topics.CONTRATS, contratId.toString(), "{illisible".getBytes(StandardCharsets.UTF_8));
        envoyer("CONTRAT_SOUSCRIT", contrat(contratId, null), Instant.now());

        // Then
        // Le message valide, placé derrière le message illisible sur la même partition, est bien traité
        await().atMost(ATTENTE).until(() -> contrats.existsById(contratId));

        // When
        declarer(contratId, LocalDate.now());

        // Then
        try (var avro = new EvenementDeserializer(); var consommateur = new KafkaConsumer<String, byte[]>(Map.of(
                "bootstrap.servers", KAFKA.getBootstrapServers(), "group.id", "test", "auto.offset.reset", "earliest",
                "request.timeout.ms", REQUETE_MAX_MS),
                new StringDeserializer(), new ByteArrayDeserializer())) {
            avro.configure(Map.of("schema.registry.url", REGISTRE), false);
            consommateur.subscribe(List.of(Topics.SINISTRES, Topics.CONTRATS + ".DLT"));
            List<String> recus = new ArrayList<>();
            await().atMost(ATTENTE).untilAsserted(() -> {
                consommateur.poll(Duration.ofMillis(500)).forEach(m -> recus.add(m.topic().endsWith(".DLT")
                        ? new String(m.value(), StandardCharsets.UTF_8)
                        : avro.deserialize(m.topic(), m.value()).type()));
                assertThat(recus).contains("SINISTRE_DECLARE", "{illisible");
            });
        }
    }
}
