package fr.novaria.iard.souscription.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.UUID;

public record DemandeSouscriptionDto(
        @NotNull UUID devisId,
        @NotNull LocalDate dateEffet,
        @NotNull @Size(max = 42) String iban,
        @AssertTrue(message = "Vous devez accepter les conditions générales") boolean conditionsAcceptees) {
}
