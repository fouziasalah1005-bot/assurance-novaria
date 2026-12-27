package fr.novaria.iard.commun.kafka;

import fr.novaria.iard.commun.dto.Evenement;
import io.confluent.kafka.serializers.KafkaAvroDeserializer;
import java.util.Map;
import org.apache.avro.generic.GenericRecord;
import org.apache.kafka.common.serialization.Deserializer;

/** Lit un message Avro avec le schéma connu du service, même si le producteur utilise une autre version compatible. */
public class EvenementDeserializer implements Deserializer<Evenement> {

    private final ConvertisseurAvro convertisseur = new ConvertisseurAvro();
    private final KafkaAvroDeserializer avro = new KafkaAvroDeserializer();

    @Override
    public void configure(Map<String, ?> configuration, boolean cle) {
        avro.configure(configuration, cle);
    }

    @Override
    public Evenement deserialize(String topic, byte[] contenu) {
        return contenu == null ? null : convertisseur.versEvenement(
                (GenericRecord) avro.deserialize(topic, contenu, convertisseur.schema(topic)));
    }

    @Override
    public void close() {
        avro.close();
    }
}
