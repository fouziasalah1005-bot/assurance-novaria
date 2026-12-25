package fr.novaria.iard.souscription.dto;

import fr.novaria.iard.souscription.enums.Formule;
import fr.novaria.iard.souscription.enums.Fractionnement;
import fr.novaria.iard.souscription.enums.Produit;
import fr.novaria.iard.souscription.enums.StatutDevis;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record DevisDto(UUID id, String reference, Produit produit, Formule formule, Fractionnement fractionnement,
                       String objetAssure, BigDecimal primeTtc, BigDecimal montantEcheance, LocalDate expireLe,
                       StatutDevis statut, UUID contratId) {
}
