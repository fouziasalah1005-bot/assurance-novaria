package fr.novaria.iard.sinistre.entity;

import fr.novaria.iard.sinistre.enums.StatutSinistre;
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
public class EtapeSinistre {

    @Enumerated(EnumType.STRING)
    private StatutSinistre statut;
    private Instant date;
    private String auteur;
    private String commentaire;
}
