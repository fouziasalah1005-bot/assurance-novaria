package fr.novaria.iard.souscription.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import fr.novaria.iard.commun.exception.RessourceIntrouvableException;
import fr.novaria.iard.commun.securite.Utilisateur;
import fr.novaria.iard.souscription.entity.Devis;
import fr.novaria.iard.souscription.exception.DevisIndisponibleException;
import fr.novaria.iard.souscription.repository.DevisRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DevisServiceTest {

    private static final LocalDate CREATION = LocalDate.of(2026, 3, 2);
    private static final Utilisateur CLAIRE = new Utilisateur("claire", "Claire", "", false);

    @Mock
    private DevisRepository devis;

    @Test
    @DisplayName("Un devis ne sert qu'une fois")
    void usageUnique() {
        // Given : un devis déjà transformé en contrat
        UUID id = enregistrer();
        DevisService service = service(CREATION.plusDays(30));
        service.utiliser(id, CLAIRE).setContratId(UUID.randomUUID());

        // When / Then
        assertThatThrownBy(() -> service.utiliser(id, CLAIRE))
                .isInstanceOf(DevisIndisponibleException.class).hasMessageContaining("déjà");
    }

    @Test
    @DisplayName("Un devis expire après 30 jours")
    void expiration() {
        // Given : un devis créé il y a 31 jours
        UUID id = enregistrer();
        DevisService service = service(CREATION.plusDays(31));

        // When / Then
        assertThatThrownBy(() -> service.utiliser(id, CLAIRE)).hasMessageContaining("expiré");
    }

    @Test
    @DisplayName("Le devis d'un autre assuré est introuvable")
    void cloisonnement() {
        // Given : le devis de Claire
        UUID id = enregistrer();
        DevisService service = service(CREATION);
        Utilisateur karim = new Utilisateur("karim", "Karim", "", false);

        // When / Then : Karim essaie de l'utiliser
        assertThatThrownBy(() -> service.utiliser(id, karim)).isInstanceOf(RessourceIntrouvableException.class);
    }

    private UUID enregistrer() {
        Devis d = Devis.builder().id(UUID.randomUUID()).assureId("claire").creeLe(CREATION)
                .expireLe(CREATION.plusDays(DevisService.VALIDITE_JOURS)).build();
        when(devis.verrouiller(d.getId())).thenReturn(Optional.of(d));
        return d.getId();
    }

    private DevisService service(LocalDate jour) {
        return new DevisService(devis, null, null,
                Clock.fixed(jour.atStartOfDay(ZoneOffset.UTC).toInstant(), ZoneOffset.UTC));
    }
}
