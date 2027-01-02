package fr.novaria.iard.contrat.controller;

import fr.novaria.iard.commun.securite.Utilisateur;
import fr.novaria.iard.contrat.dto.AvenantDto;
import fr.novaria.iard.contrat.service.AvenantService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Avenants", description = "Historique des modifications d'un contrat")
@RestController
@RequestMapping("/api/v1/contrats/{contratId}/avenants")
@RequiredArgsConstructor
public class AvenantController {

    private final AvenantService service;

    @Operation(summary = "Lister les avenants d'un contrat", description = "Du plus récent au plus ancien, avant et après.")
    @GetMapping
    List<AvenantDto> lister(@PathVariable UUID contratId, @AuthenticationPrincipal Utilisateur utilisateur) {
        return service.lister(contratId, utilisateur);
    }
}
