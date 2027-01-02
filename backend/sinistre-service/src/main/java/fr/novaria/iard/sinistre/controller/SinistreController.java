package fr.novaria.iard.sinistre.controller;

import fr.novaria.iard.commun.securite.Utilisateur;
import fr.novaria.iard.sinistre.dto.DemandeDeclarationDto;
import fr.novaria.iard.sinistre.dto.IndicateurSinistreDto;
import fr.novaria.iard.sinistre.dto.SinistreDetailDto;
import fr.novaria.iard.sinistre.dto.SinistreResumeDto;
import fr.novaria.iard.sinistre.dto.TypeSinistreDto;
import fr.novaria.iard.sinistre.enums.StatutSinistre;
import fr.novaria.iard.sinistre.service.SinistreService;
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

@Tag(name = "Sinistres", description = "Déclaration par l'assuré, suivi du dossier")
@RestController
@RequestMapping("/api/v1/sinistres")
@RequiredArgsConstructor
public class SinistreController {

    private final SinistreService service;

    @Operation(summary = "Lister les types de sinistre et leur délai de déclaration")
    @GetMapping("/types")
    List<TypeSinistreDto> types() {
        return service.types();
    }

    @Operation(summary = "Déclarer un sinistre",
            description = "La couverture est analysée, puis le dossier part vers Indemnia par Kafka.")
    @ApiResponse(responseCode = "422", description = "Date future ou type incompatible avec le contrat")
    @PreAuthorize("hasRole('ASSURE')")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    SinistreDetailDto declarer(@Valid @RequestBody DemandeDeclarationDto demande, @AuthenticationPrincipal Utilisateur utilisateur) {
        return service.declarer(demande, utilisateur);
    }

    @Operation(summary = "Rechercher des sinistres")
    @GetMapping
    PagedModel<SinistreResumeDto> rechercher(
            @RequestParam(required = false) StatutSinistre statut, @RequestParam(defaultValue = "") String texte,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int taille,
            @AuthenticationPrincipal Utilisateur utilisateur) {
        return new PagedModel<>(service.rechercher(statut, texte, page, taille, utilisateur));
    }

    @Operation(summary = "Répartition des sinistres par statut")
    @PreAuthorize("hasRole('GESTIONNAIRE')")
    @GetMapping("/indicateurs")
    List<IndicateurSinistreDto> indicateurs() {
        return service.indicateurs();
    }

    @Operation(summary = "Consulter un sinistre et son historique")
    @GetMapping("/{id}")
    SinistreDetailDto consulter(@PathVariable UUID id, @AuthenticationPrincipal Utilisateur utilisateur) {
        return service.consulter(id, utilisateur);
    }
}
