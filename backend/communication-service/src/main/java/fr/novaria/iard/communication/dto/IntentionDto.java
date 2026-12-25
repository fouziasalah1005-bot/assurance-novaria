package fr.novaria.iard.communication.dto;

import java.util.List;

/** Une entrée de la base de connaissances chatbot.json. */
public record IntentionDto(String code, List<String> exemples, String reponse, ActionDto action) {
}
