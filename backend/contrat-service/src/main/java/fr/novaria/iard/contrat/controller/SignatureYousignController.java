package fr.novaria.iard.contrat.controller;

import fr.novaria.iard.commun.securite.Utilisateur;
import fr.novaria.iard.contrat.dto.LienSignatureDto;
import fr.novaria.iard.contrat.service.SignatureYousignService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Signature Yousign", description = "Demande de signature, webhook et document signé")
@RestController
@RequestMapping("/api/v1/contrats")
@RequiredArgsConstructor
public class SignatureYousignController {

    private final SignatureYousignService service;

    @Operation(summary = "Obtenir le lien de signature Yousign",
            description = "Une demande encore valable est réutilisée : deux clics donnent le même lien.")
    @ApiResponse(responseCode = "503", description = "Yousign ne répond pas")
    @PreAuthorize("hasRole('ASSURE')")
    @PostMapping("/{id}/demandes-signature")
    LienSignatureDto demander(@PathVariable UUID id, @AuthenticationPrincipal Utilisateur utilisateur) {
        return service.demander(id, utilisateur);
    }

    @Operation(summary = "Télécharger le contrat signé")
    @GetMapping(value = "/{id}/documents-signes", produces = MediaType.APPLICATION_PDF_VALUE)
    byte[] documentSigne(@PathVariable UUID id, @AuthenticationPrincipal Utilisateur utilisateur) {
        return service.documentSigne(id, utilisateur);
    }

    /** Corps reçu brut : l'empreinte se calcule sur les octets envoyés, avant toute lecture du JSON. */
    @Operation(summary = "Recevoir un évènement de Yousign", description = "Sans jeton : la preuve est la signature HMAC.")
    @ApiResponse(responseCode = "401", description = "Signature absente ou incorrecte")
    @PostMapping("/webhooks/yousign")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void recevoir(@RequestBody byte[] corps,
                  @RequestHeader(name = "X-Yousign-Signature-256", required = false) String signature) {
        service.recevoir(corps, signature);
    }
}
