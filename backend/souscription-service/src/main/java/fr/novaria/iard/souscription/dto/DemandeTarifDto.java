package fr.novaria.iard.souscription.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import fr.novaria.iard.souscription.enums.Formule;
import fr.novaria.iard.souscription.enums.Fractionnement;
import fr.novaria.iard.souscription.enums.Produit;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;

public record DemandeTarifDto(
        @NotNull Produit produit,
        @NotNull Formule formule,
        @NotNull Fractionnement fractionnement,
        @Valid RisqueAutoDto auto,
        @Valid RisqueHabitationDto habitation) {

    /** Contrôle de saisie : le bloc « auto » ou « habitation » doit accompagner le produit choisi. */
    @JsonIgnore
    @AssertTrue(message = "La formule et la description du risque doivent correspondre au produit")
    public boolean isCoherente() {
        if (produit == null || formule == null) {
            return true; // déjà signalé par @NotNull
        }
        return formule.getProduit() == produit && (produit == Produit.AUTO ? auto != null : habitation != null);
    }
}
