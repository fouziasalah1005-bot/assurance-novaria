package fr.novaria.iard.communication.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record QuestionDto(@NotBlank @Size(max = 500) String question) {
}
