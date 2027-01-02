package fr.novaria.iard.souscription.controller;

import fr.novaria.iard.commun.securite.Utilisateur;
import fr.novaria.iard.souscription.dto.DemandeSouscriptionDto;
import fr.novaria.iard.souscription.dto.SouscriptionDto;
import fr.novaria.iard.souscription.service.SouscriptionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Souscription", description = "Transformation d'un devis en contrat")
@RestController
@RequestMapping("/api/v1/souscriptions")
@RequiredArgsConstructor
public class SouscriptionController {

    private final SouscriptionService service;

    @Operation(summary = "Souscrire à partir d'un devis",
            description = "Le contrat est créé immédiatement, à signer avec le code envoyé à l'assuré.")
    @ApiResponse(responseCode = "201", description = "Contrat créé, en attente de signature")
    @ApiResponse(responseCode = "422", description = "Devis expiré ou déjà utilisé, date ou IBAN incorrect")
    @ApiResponse(responseCode = "503", description = "contrat-service indisponible, le devis reste valable")
    @PreAuthorize("hasRole('ASSURE')")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    SouscriptionDto souscrire(@Valid @RequestBody DemandeSouscriptionDto demande,
                              @AuthenticationPrincipal Utilisateur utilisateur) {
        return service.souscrire(demande, utilisateur);
    }
}
