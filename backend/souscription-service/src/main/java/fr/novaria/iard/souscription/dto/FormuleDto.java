package fr.novaria.iard.souscription.dto;

import fr.novaria.iard.souscription.enums.Formule;
import fr.novaria.iard.souscription.enums.Garantie;
import fr.novaria.iard.souscription.enums.Produit;
import java.math.BigDecimal;
import java.util.Set;

public record FormuleDto(Formule code, Produit produit, String libelle, BigDecimal franchise, Set<Garantie> garanties) {
}
