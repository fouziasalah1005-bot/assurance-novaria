package fr.novaria.iard.communication.service;

import fr.novaria.iard.communication.entity.Dossier;
import fr.novaria.iard.communication.repository.DossierRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Dernier état connu de chaque contrat, sinistre et quittance, consulté par le chatbot. */
@Service
@RequiredArgsConstructor
public class DossierService {

    private final DossierRepository dossiers;

    /** Un évènement plus ancien que l'état connu est ignoré. */
    @Transactional
    public void actualiser(Dossier dossier) {
        boolean perime = dossiers.findById(dossier.getReference())
                .filter(connu -> connu.getMajLe().isAfter(dossier.getMajLe())).isPresent();
        if (!perime) {
            dossiers.save(dossier);
        }
    }
}
