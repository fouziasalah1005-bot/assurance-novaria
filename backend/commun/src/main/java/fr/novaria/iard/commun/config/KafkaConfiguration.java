package fr.novaria.iard.commun.config;

import fr.novaria.iard.commun.exception.MessageIllisibleException;
import fr.novaria.iard.commun.kafka.Topics;
import io.confluent.kafka.schemaregistry.client.rest.exceptions.RestClientException;
import java.io.IOException;
import java.time.Duration;
import java.util.stream.Stream;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.config.TopicConfig;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.serializer.DeserializationException;
import org.springframework.util.backoff.BackOff;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
public class KafkaConfiguration {

    private static final int PARTITIONS = 3;
    /** Un cycle complet de facturation : un service longtemps arrêté peut rattraper tout le mois. */
    private static final Duration RETENTION_METIER = Duration.ofDays(30);
    /** Une notification n'a plus d'intérêt au bout d'une semaine. */
    private static final Duration RETENTION_NOTIFICATIONS = Duration.ofDays(7);
    private static final BackOff SANS_REPRISE = new FixedBackOff(0, 0);
    private static final BackOff JUSQU_AU_RETOUR_DU_REGISTRE = new FixedBackOff(5000, FixedBackOff.UNLIMITED_ATTEMPTS);

    /**
     * Chaque partition est copiée sur 3 brokers. Une écriture est acceptée si 2 copies au moins l'ont reçue
     * (acks=all) : la perte d'un broker n'arrête rien et ne perd aucun message.
     */
    @Bean
    KafkaAdmin.NewTopics topics(@Value("${iard.kafka.repliques}") int repliques) {
        return new KafkaAdmin.NewTopics(
                Stream.of(Topics.CONTRATS, Topics.SINISTRES, Topics.DECISIONS, Topics.QUITTANCES, Topics.NOTIFICATIONS)
                        .flatMap(nom -> Stream.of(nom, nom + ".DLT"))
                        .map(nom -> topic(nom, repliques))
                        .toArray(NewTopic[]::new));
    }

    /** 3 nouvelles tentatives espacées d'une seconde, puis mise à l'écart dans « topic.DLT » sans bloquer la file. */
    @Bean
    DefaultErrorHandler gestionErreurs(KafkaTemplate<String, Object> kafka) {
        var miseALEcart = new DeadLetterPublishingRecoverer(kafka,
                (message, erreur) -> new TopicPartition(message.topic() + ".DLT", message.partition()));
        var gestion = new DefaultErrorHandler(miseALEcart, new FixedBackOff(1000, 3));
        gestion.addNotRetryableExceptions(MessageIllisibleException.class);
        // Message mal formé : écarté tout de suite. Schema Registry injoignable : le message est bon, on attend
        gestion.removeClassification(DeserializationException.class);
        gestion.setBackOffFunction((message, erreur) -> {
            if (ExceptionUtils.indexOfType(erreur, DeserializationException.class) < 0) {
                return null;
            }
            return registreInjoignable(erreur) ? JUSQU_AU_RETOUR_DU_REGISTRE : SANS_REPRISE;
        });
        return gestion;
    }

    static boolean registreInjoignable(Exception erreur) {
        return ExceptionUtils.getThrowableList(erreur).stream().anyMatch(cause ->
                cause instanceof RestClientException reponse ? reponse.getStatus() >= 500 : cause instanceof IOException);
    }

    static NewTopic topic(String nom, int repliques) {
        Duration retention = nom.startsWith(Topics.NOTIFICATIONS) ? RETENTION_NOTIFICATIONS : RETENTION_METIER;
        return TopicBuilder.name(nom).partitions(PARTITIONS).replicas(repliques)
                .config(TopicConfig.MIN_IN_SYNC_REPLICAS_CONFIG, String.valueOf(Math.max(1, repliques - 1)))
                .config(TopicConfig.RETENTION_MS_CONFIG, String.valueOf(retention.toMillis()))
                .build();
    }
}
