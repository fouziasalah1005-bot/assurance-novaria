package fr.novaria.iard.commun.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Ligne de la table « outbox » : le message est enregistré dans la même transaction que la donnée métier. */
@Entity
@Table(name = "message_sortant")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MessageSortant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String topic;
    private String cle;
    @Column(columnDefinition = "text")
    private String contenu;
    private Instant creeLe;

    public MessageSortant(String topic, String cle, String contenu, Instant creeLe) {
        this.topic = topic;
        this.cle = cle;
        this.contenu = contenu;
        this.creeLe = creeLe;
    }
}
