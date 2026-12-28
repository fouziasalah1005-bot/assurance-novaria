package fr.novaria.iard.quittance.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Verrou partagé par tous les pods, pris le temps de lancer un traitement. */
@Entity
@Table(name = "verrou_traitement")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class VerrouTraitement {

    @Id
    private String traitement;
    private UUID detenteur;
    private Instant expireLe;
}
