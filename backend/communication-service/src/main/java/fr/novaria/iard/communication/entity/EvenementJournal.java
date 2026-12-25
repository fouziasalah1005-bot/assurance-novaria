package fr.novaria.iard.communication.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Trace technique de chaque message consommé, consultable par l'API. */
@Entity
@Table(name = "journal_evenement")
@Getter
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class EvenementJournal {

    @Id
    private UUID evenementId;
    private String topic;
    private int partitionNo;
    private long position;
    private String cle;
    private String type;
    private String correlationId;
    @Column(columnDefinition = "text")
    private String contenu;
    private Instant emisLe;
    private Instant recuLe;
}
