package fr.novaria.iard.communication.controller;

import fr.novaria.iard.commun.securite.Utilisateur;
import fr.novaria.iard.communication.dto.NotificationDto;
import fr.novaria.iard.communication.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Notifications", description = "Messages issus des évènements Kafka")
@RestController
@RequestMapping("/api/communication/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService service;

    @Operation(summary = "Lister mes 30 dernières notifications")
    @GetMapping
    List<NotificationDto> lister(@AuthenticationPrincipal Utilisateur utilisateur) {
        return service.lister(utilisateur);
    }

    @Operation(summary = "Marquer toutes mes notifications comme lues")
    @PostMapping("/lecture")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void marquerLues(@AuthenticationPrincipal Utilisateur utilisateur) {
        service.marquerLues(utilisateur);
    }
}
