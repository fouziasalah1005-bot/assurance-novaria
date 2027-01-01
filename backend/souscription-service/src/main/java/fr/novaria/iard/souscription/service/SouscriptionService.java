package fr.novaria.iard.souscription.service;

import fr.novaria.iard.commun.dto.ContratCreeDto;
import fr.novaria.iard.commun.securite.Utilisateur;
import fr.novaria.iard.commun.validation.ValidateurIban;
import fr.novaria.iard.souscription.client.ContratClient;
import fr.novaria.iard.souscription.dto.DemandeSouscriptionDto;
import fr.novaria.iard.souscription.dto.SouscriptionDto;
import fr.novaria.iard.souscription.entity.Devis;
import fr.novaria.iard.souscription.exception.SouscriptionRefuseeException;
import fr.novaria.iard.souscription.mapper.SouscriptionMapper;
import java.time.Clock;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Contrôle la demande, puis fait créer le contrat par contrat-service, qui répond immédiatement (appel REST). */
@Service
@RequiredArgsConstructor
public class SouscriptionService {

    private static final int EFFET_MAX_JOURS = 60;

    private final DevisService devis;
    private final SouscriptionMapper mapper;
    private final ContratClient contrats;
    private final Clock horloge;

    @Transactional
    public SouscriptionDto souscrire(DemandeSouscriptionDto demande, Utilisateur assure) {
        LocalDate jour = LocalDate.now(horloge);
        if (demande.dateEffet().isBefore(jour) || demande.dateEffet().isAfter(jour.plusDays(EFFET_MAX_JOURS))) {
            throw new SouscriptionRefuseeException("DATE_EFFET_INVALIDE",
                    "La date d'effet doit être comprise entre aujourd'hui et dans 60 jours.");
        }
        String compte = demande.iban().replace(" ", "").toUpperCase();
        if (!ValidateurIban.estValide(compte)) {
            throw new SouscriptionRefuseeException("IBAN_INVALIDE", "Cet IBAN est incorrect. Vérifiez votre saisie.");
        }
        Devis source = devis.utiliser(demande.devisId(), assure);
        // L'IBAN complet n'est ni conservé ni transmis : seuls les 4 derniers caractères servent à l'affichage
        String ibanFin = compte.substring(compte.length() - 4);
        // Si contrat-service ne répond pas, la transaction est annulée : le devis reste utilisable
        ContratCreeDto contrat = contrats.creer(mapper.versDemandeContrat(source, ibanFin, demande.dateEffet()), assure);
        source.setContratId(contrat.id());
        return mapper.versDto(source, contrat);
    }
}
