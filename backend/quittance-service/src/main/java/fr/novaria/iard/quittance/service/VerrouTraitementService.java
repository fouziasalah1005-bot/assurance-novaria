package fr.novaria.iard.quittance.service;

import fr.novaria.iard.quittance.exception.TraitementImpossibleException;
import fr.novaria.iard.quittance.repository.VerrouTraitementRepository;
import java.util.UUID;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Exclusion entre pods : « vérifier qu'aucun traitement ne tourne, puis lancer » devient une seule opération.
 * Sans ce verrou, deux pods pourraient vérifier en même temps, puis lancer tous les deux.
 */
@Service
@RequiredArgsConstructor
public class VerrouTraitementService {

    /** Un lancement dure quelques millisecondes : ce délai ne sert que si le pod s'arrête avant de libérer. */
    private static final int EXPIRATION_SECONDES = 30;

    private final VerrouTraitementRepository verrous;

    /** Pas de transaction ici : le JobRepository de Spring Batch refuse d'être appelé dans celle d'un autre. */
    public <T> T exclusivement(String traitement, Supplier<T> lancement) {
        UUID detenteur = UUID.randomUUID();
        if (verrous.prendre(traitement, detenteur, EXPIRATION_SECONDES) == 0) {
            throw TraitementImpossibleException.enCours();
        }
        try {
            return lancement.get();
        } finally {
            verrous.liberer(traitement, detenteur);
        }
    }
}
