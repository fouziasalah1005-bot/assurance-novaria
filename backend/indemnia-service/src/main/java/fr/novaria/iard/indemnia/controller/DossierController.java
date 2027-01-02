package fr.novaria.iard.indemnia.controller;

import fr.novaria.iard.commun.securite.Utilisateur;
import fr.novaria.iard.indemnia.dto.DemandeDecisionDto;
import fr.novaria.iard.indemnia.dto.DossierDetailDto;
import fr.novaria.iard.indemnia.dto.DossierResumeDto;
import fr.novaria.iard.indemnia.dto.IndicateurDossierDto;
import fr.novaria.iard.indemnia.enums.StatutDossier;
import fr.novaria.iard.indemnia.service.DossierService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Dossiers", description = "Instruction des sinistres déclarés dans Novaria")
@RestController
@RequestMapping("/api/v1/dossiers")
@PreAuthorize("hasRole('GESTIONNAIRE_SINISTRE')")
@RequiredArgsConstructor
public class DossierController {

    private final DossierService service;

    @Operation(summary = "Rechercher des dossiers")
    @GetMapping
    PagedModel<DossierResumeDto> rechercher(
            @RequestParam(required = false) StatutDossier statut, @RequestParam(defaultValue = "") String texte,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int taille) {
        return new PagedModel<>(service.rechercher(statut, texte, page, taille));
    }

    @Operation(summary = "Répartition des dossiers par statut")
    @GetMapping("/indicateurs")
    List<IndicateurDossierDto> indicateurs() {
        return service.indicateurs();
    }

    @Operation(summary = "Consulter un dossier et son historique")
    @GetMapping("/{id}")
    DossierDetailDto consulter(@PathVariable UUID id) {
        return service.consulter(id);
    }

    @Operation(summary = "Prendre une décision",
            description = "Seules les étapes prévues par la machine à états sont acceptées. Novaria est prévenue par Kafka.")
    @ApiResponse(responseCode = "422", description = "Étape interdite, motif absent ou garantie non acquise")
    @PostMapping("/{id}/decisions")
    @ResponseStatus(HttpStatus.CREATED)
    DossierDetailDto decider(@PathVariable UUID id, @Valid @RequestBody DemandeDecisionDto demande,
                             @AuthenticationPrincipal Utilisateur utilisateur) {
        return service.decider(id, demande, utilisateur);
    }
}
