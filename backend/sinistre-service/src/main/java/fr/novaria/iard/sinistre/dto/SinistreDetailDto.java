package fr.novaria.iard.sinistre.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record SinistreDetailDto(
        SinistreResumeDto resume, UUID contratId, String lieu, String description, String analyse,
        BigDecimal franchise, BigDecimal montantExpertise, Integer vetuste,
        List<EtapeSinistreDto> etapes) {
}
