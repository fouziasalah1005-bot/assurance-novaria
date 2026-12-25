package fr.novaria.iard.commun.config;

import fr.novaria.iard.commun.exception.MessageIllisibleException;
import fr.novaria.iard.commun.kafka.Topics;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.TopicPartition;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
public class KafkaConfiguration {

    private static final int PARTITIONS = 3;

    @Bean
    KafkaAdmin.NewTopics topics() {
        return new KafkaAdmin.NewTopics(
                topic(Topics.CONTRATS), topic(Topics.SINISTRES), topic(Topics.QUITTANCES),
                topic(Topics.NOTIFICATIONS), topic(Topics.CONTRATS + ".DLT"), topic(Topics.SINISTRES + ".DLT"),
                topic(Topics.QUITTANCES + ".DLT"), topic(Topics.NOTIFICATIONS + ".DLT"));
    }

    /** 3 nouvelles tentatives espacées d'une seconde, puis mise à l'écart dans « topic.DLT » sans bloquer la file. */
    @Bean
    DefaultErrorHandler gestionErreurs(KafkaTemplate<String, String> kafka) {
        var miseALEcart = new DeadLetterPublishingRecoverer(kafka,
                (message, erreur) -> new TopicPartition(message.topic() + ".DLT", message.partition()));
        var gestion = new DefaultErrorHandler(miseALEcart, new FixedBackOff(1000, 3));
        gestion.addNotRetryableExceptions(MessageIllisibleException.class);
        return gestion;
    }

    private static NewTopic topic(String nom) {
        return TopicBuilder.name(nom).partitions(PARTITIONS).replicas(1).build();
    }
}
