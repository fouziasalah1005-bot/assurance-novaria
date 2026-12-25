package fr.novaria.iard.sinistre.dto;

import fr.novaria.iard.sinistre.enums.StatutSinistre;
import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public record SinistreDetailDto(
        SinistreResumeDto resume, UUID contratId, String lieu, String description, String analyse,
        BigDecimal franchise, BigDecimal montantExpertise, Integer vetuste, Set<StatutSinistre> suivants,
        List<EtapeSinistreDto> etapes) {
}
