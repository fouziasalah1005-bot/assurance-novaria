package fr.novaria.iard.commun.config;

import static org.assertj.core.api.Assertions.assertThat;

import io.confluent.kafka.schemaregistry.client.rest.exceptions.RestClientException;
import java.net.ConnectException;
import java.time.Duration;
import org.apache.kafka.common.config.TopicConfig;
import org.apache.kafka.common.errors.SerializationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class KafkaConfigurationTest {

    @Test
    @DisplayName("Registre en panne : on attend. Message mal formé ou schéma inconnu : on l'écarte")
    void panneOuMessageIncorrect() {
        // When / Then : le registre est en panne, on attend
        assertThat(registreInjoignable(new ConnectException("refus"))).isTrue();
        assertThat(registreInjoignable(new RestClientException("indisponible", 503, 50301))).isTrue();

        // When / Then : le message est en cause, on l'écarte
        assertThat(registreInjoignable(new RestClientException("schéma inconnu", 404, 40403))).isFalse();
        assertThat(registreInjoignable(null)).isFalse();
    }

    @ParameterizedTest(name = "{0} : {1} jours")
    @CsvSource({"iard.contrats, 30", "iard.quittances, 30", "iard.sinistres, 30", "indemnia.decisions, 30",
            "iard.contrats.DLT, 30",
            "iard.notifications, 7", "iard.notifications.DLT, 7"})
    @DisplayName("Les événements métier sont gardés 30 jours, les notifications 7 jours")
    void retentionSelonLeTopic(String nom, long jours) {
        // When
        var topic = KafkaConfiguration.topic(nom, 3);

        // Then
        assertThat(topic.configs()).containsEntry(TopicConfig.RETENTION_MS_CONFIG,
                String.valueOf(Duration.ofDays(jours).toMillis()));
    }

    private static boolean registreInjoignable(Exception cause) {
        return KafkaConfiguration.registreInjoignable(new SerializationException("lecture impossible", cause));
    }
}
