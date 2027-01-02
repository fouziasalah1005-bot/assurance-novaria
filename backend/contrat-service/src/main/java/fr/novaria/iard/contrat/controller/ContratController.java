package fr.novaria.iard.contrat.controller;

import fr.novaria.iard.commun.securite.Utilisateur;
import fr.novaria.iard.contrat.dto.ContratDto;
import fr.novaria.iard.contrat.dto.DemandeSignatureDto;
import fr.novaria.iard.contrat.dto.IndicateurContratDto;
import fr.novaria.iard.contrat.enums.Produit;
import fr.novaria.iard.contrat.enums.StatutContrat;
import fr.novaria.iard.contrat.service.ContratService;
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

@Tag(name = "Contrats", description = "Signature et vie du contrat")
@RestController
@RequestMapping("/api/v1/contrats")
@RequiredArgsConstructor
public class ContratController {

    private final ContratService service;

    @Operation(summary = "Rechercher des contrats",
            description = "Un assuré ne voit que ses contrats, un gestionnaire voit tout le portefeuille.")
    @GetMapping
    PagedModel<ContratDto> rechercher(
            @RequestParam(required = false) StatutContrat statut, @RequestParam(required = false) Produit produit,
            @RequestParam(defaultValue = "") String texte, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int taille, @AuthenticationPrincipal Utilisateur utilisateur) {
        return new PagedModel<>(service.rechercher(statut, produit, texte, page, taille, utilisateur));
    }

    @Operation(summary = "Répartition du portefeuille par produit et statut")
    @PreAuthorize("hasRole('GESTIONNAIRE')")
    @GetMapping("/indicateurs")
    List<IndicateurContratDto> indicateurs() {
        return service.indicateurs();
    }

    @Operation(summary = "Consulter un contrat")
    @ApiResponse(responseCode = "404", description = "Contrat inexistant ou appartenant à un autre assuré")
    @GetMapping("/{id}")
    ContratDto consulter(@PathVariable UUID id, @AuthenticationPrincipal Utilisateur utilisateur) {
        return service.consulter(id, utilisateur);
    }

    @Operation(summary = "Envoyer un nouveau code de signature")
    @PreAuthorize("hasRole('ASSURE')")
    @PostMapping("/{id}/codes-signature")
    @ResponseStatus(HttpStatus.ACCEPTED)
    void renvoyerCode(@PathVariable UUID id, @AuthenticationPrincipal Utilisateur utilisateur) {
        service.renvoyerCode(id, utilisateur);
    }

    @Operation(summary = "Signer le contrat avec le code reçu")
    @ApiResponse(responseCode = "422", description = "Code incorrect ou expiré")
    @PreAuthorize("hasRole('ASSURE')")
    @PostMapping("/{id}/signatures")
    ContratDto signer(@PathVariable UUID id, @Valid @RequestBody DemandeSignatureDto demande,
                      @AuthenticationPrincipal Utilisateur utilisateur) {
        return service.signer(id, demande.code(), utilisateur);
    }

    @Operation(summary = "Renoncer au contrat dans les 14 jours")
    @PreAuthorize("hasRole('ASSURE')")
    @PostMapping("/{id}/renonciations")
    ContratDto renoncer(@PathVariable UUID id, @AuthenticationPrincipal Utilisateur utilisateur) {
        return service.renoncer(id, utilisateur);
    }

    @Operation(summary = "Résilier un contrat",
            description = "Assuré : après un an, effet un mois plus tard. Gestionnaire : effet immédiat.")
    @PostMapping("/{id}/resiliations")
    ContratDto resilier(@PathVariable UUID id, @AuthenticationPrincipal Utilisateur utilisateur) {
        return service.resilier(id, utilisateur);
    }
}
