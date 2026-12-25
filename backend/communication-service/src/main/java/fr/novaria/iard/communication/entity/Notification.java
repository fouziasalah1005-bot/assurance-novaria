package fr.novaria.iard.communication.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "notification")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Notification {

    public static final String GESTIONNAIRES = "gestionnaires";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private UUID evenementId;
    private String destinataire;
    private String titre;
    private String message;
    private String lien;
    private boolean lue;
    private Instant creeLe;

    public Notification(UUID evenementId, String destinataire, String titre, String message, String lien,
                        Instant creeLe) {
        this.evenementId = evenementId;
        this.destinataire = destinataire;
        this.titre = titre;
        this.message = message;
        this.lien = lien;
        this.creeLe = creeLe;
    }
}
