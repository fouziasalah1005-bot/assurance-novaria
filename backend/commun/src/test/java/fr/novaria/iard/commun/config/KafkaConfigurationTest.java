package fr.novaria.iard.commun.config;

import static org.assertj.core.api.Assertions.assertThat;

import io.confluent.kafka.schemaregistry.client.rest.exceptions.RestClientException;
import java.net.ConnectException;
import org.apache.kafka.common.errors.SerializationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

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

    private static boolean registreInjoignable(Exception cause) {
        return KafkaConfiguration.registreInjoignable(new SerializationException("lecture impossible", cause));
    }
}
