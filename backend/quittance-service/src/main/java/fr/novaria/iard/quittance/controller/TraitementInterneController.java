package fr.novaria.iard.quittance.controller;

import fr.novaria.iard.quittance.dto.EtatTraitementDto;
import fr.novaria.iard.quittance.service.SuiviTraitementService;
import fr.novaria.iard.quittance.service.TraitementService;
import io.swagger.v3.oas.annotations.Hidden;
import java.time.LocalDate;
import java.time.YearMonth;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Réservé aux CronJobs Kubernetes : Kong ne route pas « /api/v1/traitements ». N'importe quel pod peut répondre, et un appel répété
 * est sans danger : il renvoie le traitement déjà lancé, ou reprend celui qui a échoué.
 */
@Hidden
@RestController
@RequestMapping("/api/v1/traitements")
@PreAuthorize("hasRole('GESTIONNAIRE')")
@RequiredArgsConstructor
public class TraitementInterneController {

    private final TraitementService traitements;
    private final SuiviTraitementService suivi;

    /** Sans période : le mois suivant. */
    @PostMapping("/generations")
    @ResponseStatus(HttpStatus.ACCEPTED)
    EtatTraitementDto generer(@RequestParam(required = false) YearMonth periode) {
        return traitements.planifierGeneration(periode);
    }

    /** Sans date : aujourd'hui. */
    @PostMapping("/relances")
    @ResponseStatus(HttpStatus.ACCEPTED)
    EtatTraitementDto relancer(@RequestParam(required = false) LocalDate date) {
        return traitements.planifierRelances(date);
    }

    @GetMapping("/{execution}")
    EtatTraitementDto suivre(@PathVariable long execution) {
        return suivi.etat(execution);
    }
}
