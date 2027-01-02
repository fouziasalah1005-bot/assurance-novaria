package fr.novaria.iard.quittance.controller;

import fr.novaria.iard.commun.securite.Utilisateur;
import fr.novaria.iard.quittance.dto.IndicateurQuittanceDto;
import fr.novaria.iard.quittance.dto.QuittanceDto;
import fr.novaria.iard.quittance.enums.StatutQuittance;
import fr.novaria.iard.quittance.service.QuittanceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.web.PagedModel;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Quittances", description = "Appels de cotisation et paiements")
@RestController
@RequestMapping("/api/v1/quittances")
@RequiredArgsConstructor
public class QuittanceController {

    private final QuittanceService service;

    @Operation(summary = "Rechercher des quittances",
            description = "« charge » inclut les quittances fictives du test de volume (gestionnaire).")
    @GetMapping
    PagedModel<QuittanceDto> rechercher(
            @RequestParam(required = false) StatutQuittance statut, @RequestParam(defaultValue = "") String texte,
            @RequestParam(defaultValue = "false") boolean charge, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int taille, @AuthenticationPrincipal Utilisateur utilisateur) {
        return new PagedModel<>(service.rechercher(statut, texte, charge, page, taille, utilisateur));
    }

    @Operation(summary = "Répartition des quittances par statut (hors test de volume)")
    @PreAuthorize("hasRole('GESTIONNAIRE')")
    @GetMapping("/indicateurs")
    List<IndicateurQuittanceDto> indicateurs() {
        return service.indicateurs();
    }

    @Operation(summary = "Payer une quittance (paiement simulé)")
    @PostMapping("/{id}/paiements")
    QuittanceDto payer(@PathVariable UUID id, @AuthenticationPrincipal Utilisateur utilisateur) {
        return service.payer(id, utilisateur);
    }
}
