package fr.novaria.iard.contrat.service;

import fr.novaria.iard.contrat.dto.DroitsContratDto;
import fr.novaria.iard.contrat.entity.Contrat;
import fr.novaria.iard.contrat.enums.MotifFin;
import fr.novaria.iard.contrat.enums.StatutContrat;
import fr.novaria.iard.contrat.exception.ActionContratImpossibleException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import org.springframework.stereotype.Service;

/** Règles de vie du contrat : toutes les transitions d'état passent par cette classe. */
@Service
public class CycleVieContratService {

    private static final int DELAI_RENONCIATION_JOURS = 14;
    private static final ZoneId PARIS = ZoneId.of("Europe/Paris");

    public void verifierASigner(Contrat contrat) {
        exiger(contrat.getStatut() == StatutContrat.EN_ATTENTE_SIGNATURE, "CONTRAT_DEJA_SIGNE",
                "Ce contrat n'est plus à signer.");
    }

    public void activer(Contrat contrat, Instant instant, String empreinte) {
        verifierASigner(contrat);
        // Signature tardive : la garantie ne peut pas être rétroactive
        LocalDate jour = LocalDate.ofInstant(instant, PARIS);
        if (contrat.getDateEffet().isBefore(jour)) {
            contrat.setDateEffet(jour);
        }
        contrat.setStatut(StatutContrat.ACTIF);
        contrat.setSigneLe(instant);
        contrat.setEmpreinteSignature(empreinte);
    }

    public DroitsContratDto droits(Contrat contrat, LocalDate jour) {
        return new DroitsContratDto(finRenonciation(contrat), renonciationPossible(contrat, jour),
                resiliationPossible(contrat, jour), contrat.getDateEffet().plusYears(1), modificationPossible(contrat));
    }

    /** Vente à distance : 14 jours calendaires pour changer d'avis après la signature. */
    private static LocalDate finRenonciation(Contrat contrat) {
        return contrat.getSigneLe() == null ? null
                : LocalDate.ofInstant(contrat.getSigneLe(), PARIS).plusDays(DELAI_RENONCIATION_JOURS);
    }

    public boolean renonciationPossible(Contrat contrat, LocalDate jour) {
        return enVigueur(contrat) && contrat.getDateFin() == null && !jour.isAfter(finRenonciation(contrat));
    }

    /** Résiliation infra-annuelle (« loi Hamon ») : à tout moment après un an d'engagement. */
    public boolean resiliationPossible(Contrat contrat, LocalDate jour) {
        return enVigueur(contrat) && contrat.getDateFin() == null
                && !jour.isBefore(contrat.getDateEffet().plusYears(1));
    }

    public void renoncer(Contrat contrat, LocalDate jour) {
        exiger(renonciationPossible(contrat, jour), "RENONCIATION_IMPOSSIBLE",
                "Le délai de renonciation de 14 jours est dépassé ou le contrat n'est plus en vigueur.");
        terminer(contrat, jour, MotifFin.RENONCIATION, jour);
    }

    public void resilierSurDemande(Contrat contrat, LocalDate jour) {
        exiger(resiliationPossible(contrat, jour), "RESILIATION_IMPOSSIBLE",
                "La résiliation à tout moment est possible à partir du " + contrat.getDateEffet().plusYears(1) + ".");
        terminer(contrat, jour.plusMonths(1), MotifFin.RESILIATION_INFRA_ANNUELLE, jour);
    }

    public void resilierParAssureur(Contrat contrat, MotifFin motif, LocalDate jour) {
        exiger(enVigueur(contrat), "CONTRAT_NON_EN_VIGUEUR", "Seul un contrat en vigueur peut être résilié.");
        terminer(contrat, jour, motif, jour);
    }

    /** Un contrat suspendu doit d'abord être régularisé ; un contrat qui se termine n'est plus modifié. */
    public boolean modificationPossible(Contrat contrat) {
        return contrat.getStatut() == StatutContrat.ACTIF && contrat.getDateFin() == null;
    }

    /** Le lendemain, et jamais avant le début du contrat : une garantie ne s'ajoute pas après un sinistre. */
    public LocalDate dateEffetAvenant(Contrat contrat, LocalDate jour) {
        exiger(modificationPossible(contrat), "MODIFICATION_IMPOSSIBLE",
                "Seul un contrat actif, à jour de ses paiements et sans résiliation prévue peut être modifié.");
        LocalDate demain = jour.plusDays(1);
        return demain.isBefore(contrat.getDateEffet()) ? contrat.getDateEffet() : demain;
    }

    public void suspendre(Contrat contrat, LocalDate depuis) {
        if (contrat.getStatut() == StatutContrat.ACTIF) {
            contrat.setStatut(StatutContrat.SUSPENDU);
            contrat.setSuspenduDepuis(depuis);
        }
    }

    public void reactiver(Contrat contrat) {
        if (contrat.getStatut() == StatutContrat.SUSPENDU) {
            contrat.setStatut(StatutContrat.ACTIF);
            contrat.setSuspenduDepuis(null);
        }
    }

    /** Applique une résiliation programmée arrivée à échéance. */
    public boolean cloturerSiEchu(Contrat contrat, LocalDate jour) {
        if (enVigueur(contrat) && contrat.getDateFin() != null && !contrat.getDateFin().isAfter(jour)) {
            contrat.setStatut(StatutContrat.RESILIE);
            return true;
        }
        return false;
    }

    private void terminer(Contrat contrat, LocalDate fin, MotifFin motif, LocalDate jour) {
        contrat.setDateFin(fin);
        contrat.setMotifFin(motif);
        cloturerSiEchu(contrat, jour);
    }

    private static boolean enVigueur(Contrat contrat) {
        return contrat.getStatut() == StatutContrat.ACTIF || contrat.getStatut() == StatutContrat.SUSPENDU;
    }

    private static void exiger(boolean condition, String code, String message) {
        if (!condition) {
            throw new ActionContratImpossibleException(code, message);
        }
    }
}
