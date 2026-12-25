package fr.novaria.iard.sinistre.enums;

import lombok.Getter;

/** Nature du sinistre : garantie sollicitée et délai légal de déclaration. */
@Getter
public enum TypeSinistre {
    COLLISION("AUTO", "Collision ou accident", "DOMMAGES_TOUS_ACCIDENTS", 5),
    BRIS_DE_GLACE("AUTO", "Bris de glace", "BRIS_DE_GLACE", 5),
    VOL_VEHICULE("AUTO", "Vol du véhicule", "VOL", 2),
    INCENDIE_VEHICULE("AUTO", "Incendie du véhicule", "INCENDIE", 5),
    DEGAT_DES_EAUX("HABITATION", "Dégât des eaux", "DEGAT_DES_EAUX", 5),
    CAMBRIOLAGE("HABITATION", "Cambriolage", "VOL", 2),
    INCENDIE_LOGEMENT("HABITATION", "Incendie du logement", "INCENDIE", 5);

    private final String produit;
    private final String libelle;
    private final String garantie;
    private final int delaiJoursOuvres;

    TypeSinistre(String produit, String libelle, String garantie, int delaiJoursOuvres) {
        this.produit = produit;
        this.libelle = libelle;
        this.garantie = garantie;
        this.delaiJoursOuvres = delaiJoursOuvres;
    }
}
