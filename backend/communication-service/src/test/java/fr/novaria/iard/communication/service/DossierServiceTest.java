package fr.novaria.iard.communication.service;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import fr.novaria.iard.communication.entity.Dossier;
import fr.novaria.iard.communication.repository.DossierRepository;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class DossierServiceTest {

    private static final Instant MIDI = Instant.parse("2026-03-02T12:00:00Z");

    private final DossierRepository depot = mock(DossierRepository.class);
    private final DossierService service = new DossierService(depot);

    @Test
    @DisplayName("Un évènement arrivé en retard n'écrase pas un état plus récent")
    void evenementEnRetard() {
        // Given : le dossier est déjà accepté
        when(depot.findById("SIN-1")).thenReturn(Optional.of(dossier("ACCEPTE", MIDI)));

        // When : un état plus ancien arrive
        service.actualiser(dossier("DECLARE", MIDI.minusSeconds(60)));

        // Then
        verify(depot, never()).save(any());
    }

    @Test
    @DisplayName("Un nouveau dossier ou un état plus récent est enregistré")
    void etatPlusRecent() {
        // Given : aucun dossier enregistré
        Dossier declare = dossier("DECLARE", MIDI);

        // When
        service.actualiser(declare);

        // Then
        verify(depot).save(declare);

        // Given : le dossier est maintenant déclaré
        when(depot.findById("SIN-1")).thenReturn(Optional.of(declare));
        Dossier accepte = dossier("ACCEPTE", MIDI.plusSeconds(60));

        // When
        service.actualiser(accepte);

        // Then
        verify(depot).save(accepte);
    }

    private static Dossier dossier(String statut, Instant date) {
        return new Dossier("SIN-1", "SINISTRE", "claire", "Vol", statut, date);
    }
}
