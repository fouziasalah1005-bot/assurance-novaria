package fr.novaria.iard.indemnia.entity;

import fr.novaria.iard.indemnia.enums.StatutDossier;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Embeddable
@Getter
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class EtapeDossier {

    @Enumerated(EnumType.STRING)
    private StatutDossier statut;
    private Instant date;
    private String auteur;
    private String commentaire;
}
