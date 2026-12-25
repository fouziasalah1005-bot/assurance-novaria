package fr.novaria.iard.quittance.controller;

import fr.novaria.iard.quittance.dto.AjoutContratsDto;
import fr.novaria.iard.quittance.dto.LancementDto;
import fr.novaria.iard.quittance.dto.SuiviTraitementsDto;
import fr.novaria.iard.quittance.enums.IncidentSimule;
import fr.novaria.iard.quittance.service.ContratAFacturerService;
import fr.novaria.iard.quittance.service.SuiviTraitementService;
import fr.novaria.iard.quittance.service.TraitementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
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

@Tag(name = "Traitements", description = "Lancement et suivi des traitements Spring Batch")
@RestController
@RequestMapping("/api/quittances/traitements")
@PreAuthorize("hasRole('GESTIONNAIRE')")
@RequiredArgsConstructor
public class TraitementController {

    private final TraitementService traitements;
    private final SuiviTraitementService suivi;
    private final ContratAFacturerService contrats;

    @Operation(summary = "Suivre les dernières exécutions")
    @GetMapping
    SuiviTraitementsDto suivre() {
        return suivi.suivre();
    }

    @Operation(summary = "Générer les quittances d'un mois", description = "Rejouable sans double facturation.")
    @PostMapping("/generation")
    @ResponseStatus(HttpStatus.ACCEPTED)
    LancementDto generer(@RequestParam YearMonth periode, @RequestParam(defaultValue = "AUCUN") IncidentSimule incident) {
        return traitements.genererQuittances(periode, incident);
    }

    @Operation(summary = "Reprendre une exécution en échec", description = "Repart du dernier lot validé.")
    @PostMapping("/{id}/reprise")
    @ResponseStatus(HttpStatus.ACCEPTED)
    LancementDto reprendre(@PathVariable long id) {
        return traitements.reprendre(id);
    }

    @Operation(summary = "Relancer les impayés à une date donnée")
    @PostMapping("/relances")
    @ResponseStatus(HttpStatus.ACCEPTED)
    LancementDto relancer(@RequestParam LocalDate date) {
        return traitements.relancerImpayes(date);
    }

    @Operation(summary = "Ajouter des contrats fictifs pour tester le volume",
            description = "Un contrat sur 1 000 a volontairement un montant nul, pour montrer la gestion d'anomalie.")
    @PostMapping("/portefeuille-charge")
    @ResponseStatus(HttpStatus.CREATED)
    AjoutContratsDto chargerPortefeuille(@RequestParam @Min(1) @Max(20_000) int nombre) {
        return contrats.ajouterContratsFictifs(nombre);
    }
}
