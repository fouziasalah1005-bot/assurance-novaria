package fr.novaria.iard.contrat.dto;

import fr.novaria.iard.contrat.enums.Produit;
import fr.novaria.iard.contrat.enums.StatutContrat;
import java.math.BigDecimal;

public record IndicateurContratDto(Produit produit, StatutContrat statut, long nombre, BigDecimal primes) {
}
