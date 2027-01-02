package fr.novaria.iard.indemnia.dto;

import fr.novaria.iard.indemnia.enums.StatutDossier;
import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

public record DossierDetailDto(
        DossierResumeDto resume, String lieu, String description, String analyse, BigDecimal franchise,
        BigDecimal montantExpertise, Integer vetuste, Set<StatutDossier> suivants, List<EtapeDossierDto> etapes) {
}
