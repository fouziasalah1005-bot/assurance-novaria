package fr.novaria.iard.quittance.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import fr.novaria.iard.commun.exception.RessourceIntrouvableException;
import fr.novaria.iard.commun.kafka.PublicateurEvenements;
import fr.novaria.iard.commun.securite.Utilisateur;
import fr.novaria.iard.quittance.entity.Quittance;
import fr.novaria.iard.quittance.enums.StatutQuittance;
import fr.novaria.iard.quittance.exception.PaiementImpossibleException;
import fr.novaria.iard.quittance.mapper.QuittanceMapper;
import fr.novaria.iard.quittance.repository.QuittanceRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class QuittanceServiceTest {

    private static final Utilisateur CLAIRE = new Utilisateur("claire", "Claire", "", false);

    @Mock
    private QuittanceRepository quittances;
    @Mock
    private PublicateurEvenements publicateur;
    private QuittanceService service;
    private final Quittance quittance = RelanceServiceTest.quittance();

    @BeforeEach
    void preparer() {
        service = new QuittanceService(quittances, null, null, new QuittanceMapper(), publicateur, Clock.systemUTC());
    }

    @Test
    @DisplayName("Payer le dernier impayé bloquant rétablit les garanties")
    void regularisation() {
        suspendue(false);
        service.payer(quittance.getId(), CLAIRE);
        verify(publicateur).publier(any(), eq("IMPAYES_REGULARISES"), any(), any());
    }

    @Test
    @DisplayName("S'il reste un impayé bloquant, les garanties restent suspendues")
    void regularisationPartielle() {
        suspendue(true);
        service.payer(quittance.getId(), CLAIRE);
        verify(publicateur, never()).publier(any(), eq("IMPAYES_REGULARISES"), any(), any());
    }

    @Test
    @DisplayName("Un assuré ne peut pas payer la quittance d'un autre")
    void cloisonnement() {
        UUID id = quittance.getId();
        when(quittances.findById(id)).thenReturn(Optional.of(quittance));
        Utilisateur karim = new Utilisateur("karim", "Karim", "", false);
        assertThatThrownBy(() -> service.payer(id, karim)).isInstanceOf(RessourceIntrouvableException.class);
    }

    @Test
    @DisplayName("Une quittance ne se paie qu'une fois, et un paiement reçu n'est pas annulé")
    void paiementUnique() {
        LocalDate jour = quittance.getDateEcheance();
        service.solder(quittance, jour);
        assertThatThrownBy(() -> service.solder(quittance, jour))
                .isInstanceOf(PaiementImpossibleException.class).hasMessageContaining("déjà");
        when(quittances.findByContratId(quittance.getContratId())).thenReturn(List.of(quittance));
        service.annulerApresFin(quittance.getContratId(), jour, true);
        assertThat(quittance.getStatut()).isEqualTo(StatutQuittance.PAYEE);
    }

    private void suspendue(boolean resteUnImpaye) {
        quittance.setStatut(StatutQuittance.GARANTIES_SUSPENDUES);
        when(quittances.findById(quittance.getId())).thenReturn(Optional.of(quittance));
        when(quittances.existsByContratIdAndStatut(quittance.getContratId(), StatutQuittance.GARANTIES_SUSPENDUES))
                .thenReturn(resteUnImpaye);
    }
}
