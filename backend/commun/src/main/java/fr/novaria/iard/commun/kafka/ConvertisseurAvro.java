package fr.novaria.iard.commun.kafka;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import fr.novaria.iard.commun.dto.Evenement;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.math.RoundingMode;
import java.nio.ByteBuffer;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.apache.avro.Conversions.DecimalConversion;
import org.apache.avro.LogicalTypes;
import org.apache.avro.Schema;
import org.apache.avro.generic.GenericData;
import org.apache.avro.generic.GenericRecord;
import org.springframework.stereotype.Component;

/**
 * Passe d'un {@link Evenement} à un message Avro, et inversement.
 * Le contrat de chaque topic est dans resources/avro/(topic).avsc.
 */
@Component
public class ConvertisseurAvro {

    private static final DecimalConversion DECIMAL = new DecimalConversion();

    private final Map<String, Schema> schemas = new ConcurrentHashMap<>();
    // Garde les montants exacts : 150.00 ne devient pas 1.5E+2
    private final JsonNodeFactory json = JsonNodeFactory.withExactBigDecimals(true);

    /** Un topic et son .DLT partagent le même schéma. */
    public Schema schema(String topic) {
        return schemas.computeIfAbsent(topic.replaceFirst("\\.DLT$", ""), ConvertisseurAvro::charger);
    }

    /** Échoue si l'évènement ne respecte pas le contrat du topic. */
    public GenericRecord versAvro(String topic, Evenement evenement) {
        ObjectNode enveloppe = json.objectNode()
                .put("id", evenement.id().toString())
                .put("type", evenement.type())
                .put("cle", evenement.cle())
                .put("date", evenement.date().toString())
                .put("correlationId", evenement.correlationId());
        enveloppe.set("donnees", evenement.donnees());
        return (GenericRecord) versAvro(enveloppe, schema(topic), "evenement");
    }

    public Evenement versEvenement(GenericRecord message) {
        Object correlationId = message.get("correlationId");
        return new Evenement(
                UUID.fromString(message.get("id").toString()),
                message.get("type").toString(),
                message.get("cle").toString(),
                Instant.EPOCH.plus((Long) message.get("date"), ChronoUnit.MICROS),
                correlationId == null ? null : correlationId.toString(),
                versJson(message.get("donnees"), message.getSchema().getField("donnees").schema()));
    }

    private static Object versAvro(JsonNode valeur, Schema schema, String champ) {
        if (valeur == null || valeur.isNull()) {
            if (schema.isNullable()) {
                return null;
            }
            throw new IllegalArgumentException("Champ obligatoire absent : " + champ);
        }
        Schema type = nonNul(schema);
        return switch (type.getType()) {
            case RECORD -> {
                GenericRecord message = new GenericData.Record(type);
                type.getFields().forEach(f -> message.put(f.pos(),
                        versAvro(valeur.get(f.name()), f.schema(), champ + "." + f.name())));
                yield message;
            }
            case ARRAY -> {
                List<Object> elements = new ArrayList<>();
                valeur.forEach(v -> elements.add(versAvro(v, type.getElementType(), champ)));
                yield elements;
            }
            case STRING -> valeur.asText();
            case BOOLEAN -> valeur.booleanValue();
            case INT -> estUneDate(type) ? (int) LocalDate.parse(valeur.asText()).toEpochDay() : valeur.intValue();
            case LONG -> ChronoUnit.MICROS.between(Instant.EPOCH, Instant.parse(valeur.asText()));
            case BYTES -> {
                int decimales = ((LogicalTypes.Decimal) type.getLogicalType()).getScale();
                yield DECIMAL.toBytes(valeur.decimalValue().setScale(decimales, RoundingMode.HALF_UP),
                        type, type.getLogicalType());
            }
            default -> throw new IllegalArgumentException("Type Avro non géré : " + type.getType());
        };
    }

    private JsonNode versJson(Object valeur, Schema schema) {
        if (valeur == null) {
            return json.nullNode();
        }
        Schema type = nonNul(schema);
        return switch (type.getType()) {
            case RECORD -> {
                ObjectNode objet = json.objectNode();
                type.getFields().forEach(f ->
                        objet.set(f.name(), versJson(((GenericRecord) valeur).get(f.pos()), f.schema())));
                yield objet;
            }
            case ARRAY -> {
                ArrayNode liste = json.arrayNode();
                ((List<?>) valeur).forEach(v -> liste.add(versJson(v, type.getElementType())));
                yield liste;
            }
            case BOOLEAN -> json.booleanNode((Boolean) valeur);
            case INT -> estUneDate(type) ? json.textNode(LocalDate.ofEpochDay((Integer) valeur).toString())
                    : json.numberNode((Integer) valeur);
            case LONG -> json.textNode(Instant.EPOCH.plus((Long) valeur, ChronoUnit.MICROS).toString());
            case BYTES -> json.numberNode(
                    DECIMAL.fromBytes((ByteBuffer) valeur, type, type.getLogicalType()));
            default -> json.textNode(valeur.toString());
        };
    }

    private static boolean estUneDate(Schema type) {
        return type.getLogicalType() instanceof LogicalTypes.Date;
    }

    /** Un champ facultatif est une union [null, type] : on garde le type. */
    private static Schema nonNul(Schema schema) {
        return schema.isUnion()
                ? schema.getTypes().stream().filter(s -> s.getType() != Schema.Type.NULL).findFirst().orElseThrow()
                : schema;
    }

    private static Schema charger(String topic) {
        try (InputStream fichier = ConvertisseurAvro.class.getResourceAsStream("/avro/" + topic + ".avsc")) {
            if (fichier == null) {
                throw new IllegalArgumentException("Aucun schéma Avro pour le topic " + topic);
            }
            return new Schema.Parser().parse(fichier);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
