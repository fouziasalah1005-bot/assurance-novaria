package fr.novaria.iard.commun.kafka;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import fr.novaria.iard.commun.dto.ContratEvenement;
import fr.novaria.iard.commun.dto.DecisionEvenement;
import fr.novaria.iard.commun.dto.DeclarationSinistre;
import fr.novaria.iard.commun.dto.DemandeNotification;
import fr.novaria.iard.commun.dto.Evenement;
import fr.novaria.iard.commun.dto.QuittanceEvenement;
import fr.novaria.iard.commun.dto.SinistreEvenement;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import org.apache.avro.Schema;
import org.apache.avro.SchemaCompatibility;
import org.apache.avro.SchemaCompatibility.SchemaCompatibilityType;
import org.apache.kafka.common.errors.SerializationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/** Écriture puis lecture en Avro, avec le registre en mémoire de Confluent (mock://). */
class EvenementAvroTest {

    private static final UUID ID = UUID.fromString("00000000-0000-4000-8000-000000000001");
    private static final LocalDate JOUR = LocalDate.of(2026, 3, 2);

    private final ObjectMapper json = JsonMapper.builder().findAndAddModules()
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS).build(); // comme spring.jackson dans commun.yml
    private final LecteurEvenements lecteur = new LecteurEvenements(json);
    private final EvenementSerializer ecriture = new EvenementSerializer();
    private final EvenementDeserializer lecture = new EvenementDeserializer();

    @BeforeEach
    void configurer() {
        Map<String, String> registre = Map.of("schema.registry.url", "mock://evenement-avro");
        ecriture.configure(registre, false);
        lecture.configure(registre, false);
    }

    static Stream<Arguments> evenements() {
        return Stream.of(
                Arguments.of(Topics.CONTRATS, new ContratEvenement(ID, "CTR-1", "claire", "Claire Martin", "AUTO",
                        "TOUS_RISQUES", "Clio", Set.of("VOL"), new BigDecimal("150.00"), "MENSUEL",
                        new BigDecimal("42.35"), JOUR, null, null, "ACTIF", null)),
                Arguments.of(Topics.SINISTRES, new SinistreEvenement(ID, "SIN-1", "CTR-1", "claire", "Claire Martin",
                        "BRIS_DE_GLACE", "DECLARE", true, null, "", new DeclarationSinistre(JOUR, JOUR.plusDays(1), "Lyon", "Pare-brise fissuré",
                        new BigDecimal("640.00"), new BigDecimal("250.00"), false, "Garantie acquise"))),
                Arguments.of(Topics.DECISIONS, new DecisionEvenement(ID, "SIN-1", "ACCEPTE", "Nadia Benali",
                        "Facture conforme", new BigDecimal("640.00"), 10, new BigDecimal("326.00"))),
                Arguments.of(Topics.QUITTANCES, new QuittanceEvenement(ID, "QUI-1", ID, "CTR-1", "karim",
                        "Karim Haddad", new BigDecimal("1234.50"), JOUR, "IMPAYEE", JOUR.plusDays(10))),
                Arguments.of(Topics.NOTIFICATIONS, new DemandeNotification("claire", "Titre", "Message", null)));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("evenements")
    @DisplayName("Un évènement écrit en Avro est relu à l'identique, champs vides compris")
    void allerRetour(String topic, Object donnees) {
        // Given
        Evenement envoye = evenement(donnees);

        // When
        Evenement recu = lecture.deserialize(topic, ecriture.serialize(topic, envoye));

        // Then
        assertThat(recu).usingRecursiveComparison().ignoringFields("donnees").isEqualTo(envoye);
        assertThat(lecteur.donnees(recu, donnees.getClass())).isEqualTo(donnees);
    }

    @Test
    @DisplayName("Un champ obligatoire absent est refusé avant l'envoi, avec son nom")
    void horsContrat() {
        // Given : une notification sans destinataire
        Evenement incomplet = evenement(new DemandeNotification(null, "Titre", "Message", null));

        // When / Then
        assertThatThrownBy(() -> ecriture.serialize(Topics.NOTIFICATIONS, incomplet))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("evenement.donnees.assureId");
    }

    @Test
    @DisplayName("Un message qui n'est pas de l'Avro est refusé à la lecture, et recopié tel quel dans le .DLT")
    void messageIllisible() {
        // Given
        byte[] brut = "{pas de l'avro".getBytes(StandardCharsets.UTF_8);

        // When / Then
        assertThatThrownBy(() -> lecture.deserialize(Topics.SINISTRES, brut)).isInstanceOf(SerializationException.class);
        assertThat(ecriture.serialize(Topics.SINISTRES + ".DLT", brut)).isSameAs(brut);
    }

    @Test
    @DisplayName("Ajouter un champ facultatif est compatible, retirer la valeur par défaut ne l'est pas")
    void evolutionDuSchema() {
        // Given
        Schema actuel = new ConvertisseurAvro().schema(Topics.NOTIFICATIONS);
        String fin = "\"name\":\"lien\",\"type\":[\"null\",\"string\"],\"default\":null}";
        assertThat(actuel.toString()).contains(fin);

        // When / Then : ajout d'un champ facultatif
        assertThat(compatibilite(actuel, fin + ",{\"name\":\"canal\",\"type\":[\"null\",\"string\"],\"default\":null}", fin))
                .isEqualTo(SchemaCompatibilityType.COMPATIBLE);

        // When / Then : ajout d'un champ sans valeur par défaut
        assertThat(compatibilite(actuel, fin + ",{\"name\":\"canal\",\"type\":\"string\"}", fin))
                .isEqualTo(SchemaCompatibilityType.INCOMPATIBLE);
    }

    private static SchemaCompatibilityType compatibilite(Schema actuel, String nouvelleFin, String fin) {
        Schema nouveau = new Schema.Parser().parse(actuel.toString().replace(fin, nouvelleFin));
        return SchemaCompatibility.checkReaderWriterCompatibility(nouveau, actuel).getType();
    }

    private Evenement evenement(Object donnees) {
        return new Evenement(ID, "TYPE", "cle", Instant.parse("2026-03-02T09:00:00.123456Z"), "corr-1",
                json.valueToTree(donnees));
    }
}
