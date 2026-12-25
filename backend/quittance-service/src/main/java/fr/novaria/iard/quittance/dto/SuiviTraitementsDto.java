package fr.novaria.iard.quittance.dto;

import java.util.List;

public record SuiviTraitementsDto(long contratsActifs, List<ExecutionDto> executions) {
}
