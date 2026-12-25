package fr.novaria.iard.communication.controller;

import fr.novaria.iard.communication.dto.EvenementJournalDto;
import fr.novaria.iard.communication.service.JournalService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Évènements", description = "Journal des messages Kafka consommés")
@RestController
@RequestMapping("/api/communication/evenements")
@PreAuthorize("hasRole('GESTIONNAIRE')")
@RequiredArgsConstructor
public class JournalController {

    private final JournalService service;

    @Operation(summary = "Lister les derniers évènements reçus")
    @GetMapping
    List<EvenementJournalDto> derniers(@RequestParam(required = false) String topic,
                                       @RequestParam(defaultValue = "50") int limite) {
        return service.derniers(topic, limite);
    }
}
