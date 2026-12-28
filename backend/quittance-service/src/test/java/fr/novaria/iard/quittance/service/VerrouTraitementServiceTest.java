package fr.novaria.iard.quittance.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import fr.novaria.iard.quittance.exception.TraitementImpossibleException;
import fr.novaria.iard.quittance.repository.VerrouTraitementRepository;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class VerrouTraitementServiceTest {

    @Mock
    private VerrouTraitementRepository verrous;
    @InjectMocks
    private VerrouTraitementService service;

    @Test
    @DisplayName("Verrou pris par un autre pod : rien n'est lancé, et son verrou n'est pas retiré")
    void dejaPris() {
        // Given : un autre pod détient le verrou
        when(verrous.prendre(eq("job"), any(), anyInt())).thenReturn(0);
        AtomicBoolean lance = new AtomicBoolean();

        // When / Then
        assertThatThrownBy(() -> service.exclusivement("job", () -> {
            lance.set(true);
            return null;
        })).isInstanceOf(TraitementImpossibleException.class);

        // Then
        assertThat(lance).isFalse();
        verify(verrous, never()).liberer(any(), any());
    }

    @Test
    @DisplayName("Le verrou est rendu même si le lancement échoue")
    void renduApresErreur() {
        // Given : le verrou est obtenu
        when(verrous.prendre(eq("job"), any(), anyInt())).thenReturn(1);

        // When / Then : le lancement échoue
        assertThatThrownBy(() -> service.exclusivement("job", () -> {
            throw new IllegalStateException("base indisponible");
        })).isInstanceOf(IllegalStateException.class);

        // Then
        verify(verrous).liberer(eq("job"), any());
    }
}
