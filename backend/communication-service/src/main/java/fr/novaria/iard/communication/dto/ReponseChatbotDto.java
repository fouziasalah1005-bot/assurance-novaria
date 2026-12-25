package fr.novaria.iard.communication.dto;

import java.util.List;

public record ReponseChatbotDto(String texte, String intention, double confiance, ActionDto action,
                                List<String> suggestions) {
}
