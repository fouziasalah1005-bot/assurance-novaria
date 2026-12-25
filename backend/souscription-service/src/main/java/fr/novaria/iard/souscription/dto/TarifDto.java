package fr.novaria.iard.souscription.dto;

import fr.novaria.iard.souscription.enums.Garantie;
import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

/** Résultat détaillé : chaque ligne explique à l'assuré ce qui fait varier son prix. */
public record TarifDto(
        BigDecimal primeHt, BigDecimal taxes, BigDecimal primeTtc, BigDecimal montantEcheance, int echeancesParAn,
        BigDecimal franchise, Set<Garantie> garanties, List<LigneTarifDto> detail) {
}
