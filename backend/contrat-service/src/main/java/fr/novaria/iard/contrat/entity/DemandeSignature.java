package fr.novaria.iard.contrat.entity;

import fr.novaria.iard.contrat.enums.StatutDemandeSignature;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Demande envoyée à Yousign. « empreinte » est le SHA-256 du PDF transmis. */
@Entity
@Table(name = "demande_signature")
@Getter
@Setter
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class DemandeSignature {

    @Id
    private String id;
    private UUID contratId;
    private String documentId;
    private String lien;
    private String empreinte;
    @Enumerated(EnumType.STRING)
    private StatutDemandeSignature statut;
    private Instant creeLe;
    private Instant expireLe;
}
