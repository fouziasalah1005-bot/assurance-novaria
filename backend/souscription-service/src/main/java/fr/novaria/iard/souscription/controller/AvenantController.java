package fr.novaria.iard.souscription.controller;

import fr.novaria.iard.commun.dto.AvenantCreeDto;
import fr.novaria.iard.commun.securite.Utilisateur;
import fr.novaria.iard.souscription.dto.DemandeTarifDto;
import fr.novaria.iard.souscription.dto.ModificationContratDto;
import fr.novaria.iard.souscription.dto.TarifDto;
import fr.novaria.iard.souscription.service.AvenantService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Avenants", description = "Modification d'un contrat en cours : formule, véhicule ou logement")
@RestController
@RequestMapping("/api/v1/souscriptions/contrats/{contratId}")
@PreAuthorize("hasRole('ASSURE')")
@RequiredArgsConstructor
public class AvenantController {

    private final AvenantService service;

    @Operation(summary = "Lire les déclarations actuelles du contrat")
    @GetMapping("/declarations")
    DemandeTarifDto declarations(@PathVariable UUID contratId, @AuthenticationPrincipal Utilisateur utilisateur) {
        return service.declarations(contratId, utilisateur);
    }

    @Operation(summary = "Calculer le prix après modification", description = "Rien n'est enregistré.")
    @PostMapping("/avenants/simulations")
    TarifDto simuler(@PathVariable UUID contratId, @Valid @RequestBody ModificationContratDto modification,
                     @AuthenticationPrincipal Utilisateur utilisateur) {
        return service.simuler(contratId, modification, utilisateur);
    }

    @Operation(summary = "Enregistrer l'avenant", description = "Le prix est recalculé côté serveur. Effet le lendemain.")
    @ApiResponse(responseCode = "201", description = "Avenant enregistré, contrat modifié")
    @ApiResponse(responseCode = "422", description = "Risque refusé, contrat non modifiable ou aucun changement")
    @ApiResponse(responseCode = "503", description = "contrat-service indisponible, rien n'a changé")
    @PostMapping("/avenants")
    @ResponseStatus(HttpStatus.CREATED)
    AvenantCreeDto creer(@PathVariable UUID contratId, @Valid @RequestBody ModificationContratDto modification,
                         @AuthenticationPrincipal Utilisateur utilisateur) {
        return service.creer(contratId, modification, utilisateur);
    }
}
