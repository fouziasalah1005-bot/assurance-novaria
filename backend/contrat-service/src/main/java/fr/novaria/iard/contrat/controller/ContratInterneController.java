package fr.novaria.iard.contrat.controller;

import fr.novaria.iard.commun.dto.ContratCreeDto;
import fr.novaria.iard.commun.dto.DemandeContratDto;
import fr.novaria.iard.commun.securite.Utilisateur;
import fr.novaria.iard.contrat.service.ContratService;
import io.swagger.v3.oas.annotations.Hidden;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Réservé à souscription-service. Kong ne route que « /api » : un navigateur ne peut pas atteindre cette adresse,
 * donc pas créer un contrat en choisissant son prix.
 */
@Hidden
@RestController
@RequestMapping("/interne/contrats")
@RequiredArgsConstructor
public class ContratInterneController {

    private final ContratService service;

    @PreAuthorize("hasRole('ASSURE')")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ContratCreeDto creer(@RequestBody DemandeContratDto demande, @AuthenticationPrincipal Utilisateur utilisateur) {
        return service.creer(demande, utilisateur);
    }
}
