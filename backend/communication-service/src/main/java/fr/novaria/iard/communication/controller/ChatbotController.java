package fr.novaria.iard.communication.controller;

import fr.novaria.iard.commun.securite.Utilisateur;
import fr.novaria.iard.communication.dto.QuestionDto;
import fr.novaria.iard.communication.dto.ReponseChatbotDto;
import fr.novaria.iard.communication.service.ChatbotService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Chatbot", description = "Réponses automatiques aux assurés")
@RestController
@RequestMapping("/api/communication/chatbot")
@RequiredArgsConstructor
public class ChatbotController {

    private final ChatbotService service;

    @Operation(summary = "Poser une question",
            description = "La réponse s'appuie sur la base de connaissances et sur les dossiers de l'assuré connecté.")
    @PostMapping
    ReponseChatbotDto demander(@Valid @RequestBody QuestionDto question, @AuthenticationPrincipal Utilisateur utilisateur) {
        return service.repondre(question.question(), utilisateur);
    }
}
