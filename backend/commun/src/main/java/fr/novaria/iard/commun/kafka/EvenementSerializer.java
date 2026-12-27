package fr.novaria.iard.commun.kafka;

import fr.novaria.iard.commun.dto.Evenement;
import io.confluent.kafka.serializers.KafkaAvroSerializer;
import java.util.Map;
import org.apache.kafka.common.serialization.Serializer;

/**
 * Écrit un évènement en Avro. KafkaAvroSerializer enregistre le schéma dans Schema Registry,
 * puis place son identifiant au début du message.
 */
public class EvenementSerializer implements Serializer<Object> {

    private final ConvertisseurAvro convertisseur = new ConvertisseurAvro();
    private final KafkaAvroSerializer avro = new KafkaAvroSerializer();

    @Override
    public void configure(Map<String, ?> configuration, boolean cle) {
        avro.configure(configuration, cle);
    }

    @Override
    public byte[] serialize(String topic, Object valeur) {
        // Un message illisible part dans le topic .DLT tel qu'il a été reçu
        return valeur instanceof byte[] brut
                ? brut
                : avro.serialize(topic, convertisseur.versAvro(topic, (Evenement) valeur));
    }

    @Override
    public void close() {
        avro.close();
    }
}
