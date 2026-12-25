package fr.novaria.iard.sinistre.dto;

import fr.novaria.iard.sinistre.enums.TypeSinistre;

public record TypeSinistreDto(TypeSinistre code, String produit, String libelle, String garantie,
                              int delaiJoursOuvres) {
}
