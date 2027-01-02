package fr.novaria.iard.souscription.controller;

import fr.novaria.iard.souscription.dto.DemandeTarifDto;
import fr.novaria.iard.souscription.dto.FormuleDto;
import fr.novaria.iard.souscription.dto.TarifDto;
import fr.novaria.iard.souscription.service.TarificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Tarification", description = "Calcul de prix sans enregistrement")
@RestController
@RequestMapping("/api/v1/souscriptions")
@RequiredArgsConstructor
public class TarificationController {

    private final TarificationService service;

    @Operation(summary = "Lister les formules et leurs garanties")
    @GetMapping("/formules")
    List<FormuleDto> formules() {
        return service.formules();
    }

    @Operation(summary = "Simuler un tarif", description = "Ouvert sans compte. Renvoie la prime et le détail de chaque critère.")
    @ApiResponse(responseCode = "200", description = "Tarif calculé")
    @ApiResponse(responseCode = "422", description = "Risque refusé par une règle de souscription")
    @PostMapping("/tarifications")
    TarifDto simuler(@Valid @RequestBody DemandeTarifDto demande) {
        return service.calculer(demande);
    }
}
