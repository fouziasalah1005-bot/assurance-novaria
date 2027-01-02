package fr.novaria.iard.souscription.controller;

import fr.novaria.iard.commun.securite.Utilisateur;
import fr.novaria.iard.souscription.dto.DemandeTarifDto;
import fr.novaria.iard.souscription.dto.DevisDetailDto;
import fr.novaria.iard.souscription.dto.DevisDto;
import fr.novaria.iard.souscription.service.DevisService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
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

@Tag(name = "Devis", description = "Enregistrement d'un tarif valable 30 jours")
@RestController
@RequestMapping("/api/v1/devis")
@PreAuthorize("hasRole('ASSURE')")
@RequiredArgsConstructor
public class DevisController {

    private final DevisService service;

    @Operation(summary = "Enregistrer un devis", description = "Le prix est toujours recalculé côté serveur.")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    DevisDto creer(@Valid @RequestBody DemandeTarifDto demande, @AuthenticationPrincipal Utilisateur utilisateur) {
        return service.creer(demande, utilisateur);
    }

    @Operation(summary = "Lister mes devis")
    @GetMapping
    List<DevisDto> lister(@AuthenticationPrincipal Utilisateur utilisateur) {
        return service.lister(utilisateur);
    }

    @Operation(summary = "Consulter un devis")
    @GetMapping("/{id}")
    DevisDetailDto consulter(@PathVariable UUID id, @AuthenticationPrincipal Utilisateur utilisateur) {
        return service.consulter(id, utilisateur);
    }
}
