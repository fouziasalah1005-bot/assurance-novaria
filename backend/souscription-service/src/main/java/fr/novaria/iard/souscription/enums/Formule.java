package fr.novaria.iard.souscription.enums;

import static fr.novaria.iard.souscription.enums.Garantie.*;

import java.math.BigDecimal;
import java.util.EnumSet;
import java.util.Set;
import lombok.Getter;

/** Formules commerciales : garanties incluses et franchise appliquée en cas de sinistre. */
@Getter
public enum Formule {
    TIERS(Produit.AUTO, "Au tiers", 0, EnumSet.of(RESPONSABILITE_CIVILE, ASSISTANCE)),
    TIERS_PLUS(Produit.AUTO, "Tiers étendu", 300,
            EnumSet.of(RESPONSABILITE_CIVILE, ASSISTANCE, BRIS_DE_GLACE, VOL, INCENDIE, CATASTROPHE_NATURELLE)),
    TOUS_RISQUES(Produit.AUTO, "Tous risques", 250,
            EnumSet.of(RESPONSABILITE_CIVILE, ASSISTANCE, BRIS_DE_GLACE, VOL, INCENDIE, CATASTROPHE_NATURELLE,
                    DOMMAGES_TOUS_ACCIDENTS)),
    ESSENTIEL(Produit.HABITATION, "Essentiel", 300,
            EnumSet.of(RESPONSABILITE_CIVILE, INCENDIE, DEGAT_DES_EAUX, CATASTROPHE_NATURELLE)),
    CONFORT(Produit.HABITATION, "Confort", 200,
            EnumSet.of(RESPONSABILITE_CIVILE, INCENDIE, DEGAT_DES_EAUX, CATASTROPHE_NATURELLE, VOL)),
    INTEGRAL(Produit.HABITATION, "Intégral", 100,
            EnumSet.of(RESPONSABILITE_CIVILE, INCENDIE, DEGAT_DES_EAUX, CATASTROPHE_NATURELLE, VOL, BRIS_DE_GLACE,
                    ASSISTANCE));

    private final Produit produit;
    private final String libelle;
    private final BigDecimal franchise;
    private final Set<Garantie> garanties;

    Formule(Produit produit, String libelle, int franchise, Set<Garantie> garanties) {
        this.produit = produit;
        this.libelle = libelle;
        this.franchise = BigDecimal.valueOf(franchise);
        this.garanties = garanties;
    }
}
