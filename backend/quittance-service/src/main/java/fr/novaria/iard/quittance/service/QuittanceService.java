package fr.novaria.iard.quittance.service;

import fr.novaria.iard.commun.exception.RessourceIntrouvableException;
import fr.novaria.iard.commun.kafka.PublicateurEvenements;
import fr.novaria.iard.commun.kafka.Topics;
import fr.novaria.iard.commun.securite.Utilisateur;
import fr.novaria.iard.commun.service.Pagination;
import fr.novaria.iard.quittance.dto.IndicateurQuittanceDto;
import fr.novaria.iard.quittance.dto.QuittanceDto;
import fr.novaria.iard.quittance.entity.Quittance;
import fr.novaria.iard.quittance.enums.StatutQuittance;
import fr.novaria.iard.quittance.exception.PaiementImpossibleException;
import fr.novaria.iard.quittance.mapper.QuittanceMapper;
import fr.novaria.iard.quittance.repository.AppelCotisationLotRepository;
import fr.novaria.iard.quittance.repository.QuittanceLotRepository;
import fr.novaria.iard.quittance.repository.QuittanceRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Émission, paiement et annulation des quittances. */
@Service
@RequiredArgsConstructor
public class QuittanceService {

    private static final int DELAI_PAIEMENT_JOURS = 10;

    private final QuittanceRepository quittances;
    private final QuittanceLotRepository lots;
    private final AppelCotisationLotRepository appels;
    private final QuittanceMapper mapper;
    private final PublicateurEvenements publicateur;
    private final Clock horloge;

    @Transactional(readOnly = true)
    public Page<QuittanceDto> rechercher(StatutQuittance statut, String texte, boolean charge, int page, int taille,
                                         Utilisateur utilisateur) {
        return quittances.rechercher(utilisateur.gestionnaire() ? null : utilisateur.id(), statut, charge,
                texte.trim().toLowerCase(), Pagination.de(page, taille,
                        Sort.by("dateEcheance").descending().and(Sort.by("numero")))).map(mapper::versDto);
    }

    @Transactional(readOnly = true)
    public List<IndicateurQuittanceDto> indicateurs() {
        return quittances.repartition().stream().map(mapper::versIndicateur).toList();
    }

    /** Enregistre un lot et ses appels de cotisation. Rejouable : renvoie le nombre de quittances nouvelles. */
    @Transactional
    public int emettre(List<Quittance> lot) {
        List<Quittance> nouvelles = lots.insererNouvelles(lot);
        Instant maintenant = horloge.instant();
        appels.inserer(nouvelles.stream()
                .map(q -> mapper.versAppel(q, q.getDateEcheance().plusDays(DELAI_PAIEMENT_JOURS), maintenant)).toList());
        nouvelles.stream().filter(q -> !q.isCharge()).forEach(q -> publier("QUITTANCE_EMISE", q, null));
        return nouvelles.size();
    }

    @Transactional(readOnly = true)
    public BigDecimal montantTotal(YearMonth periode) {
        return quittances.montantTotal(periode.atDay(1), periode.plusMonths(1).atDay(1));
    }

    /** Paiement simulé : aucun prestataire bancaire n'est appelé. */
    @Transactional
    public QuittanceDto payer(UUID id, Utilisateur utilisateur) {
        Quittance quittance = quittances.findById(id)
                .filter(q -> utilisateur.peutConsulter(q.getAssureId()))
                .orElseThrow(() -> new RessourceIntrouvableException("Quittance", id));
        boolean suspendait = quittance.getStatut() == StatutQuittance.GARANTIES_SUSPENDUES;
        LocalDate jour = LocalDate.now(horloge);
        solder(quittance, jour);
        quittances.flush();
        publier("QUITTANCE_PAYEE", quittance, jour);
        // Les garanties ne sont rétablies que lorsque tous les impayés bloquants sont réglés
        if (suspendait && !quittances.existsByContratIdAndStatut(quittance.getContratId(),
                StatutQuittance.GARANTIES_SUSPENDUES)) {
            publier("IMPAYES_REGULARISES", quittance, jour);
        }
        return mapper.versDto(quittance);
    }

    public void solder(Quittance quittance, LocalDate jour) {
        if (!aPayer(quittance)) {
            throw new PaiementImpossibleException("QUITTANCE_SOLDEE", "Cette quittance est déjà réglée ou annulée.");
        }
        if (quittance.getStatut() == StatutQuittance.RESILIATION) {
            throw new PaiementImpossibleException("CONTRAT_RESILIE",
                    "Le contrat est résilié pour impayé : contactez un gestionnaire pour solder votre dossier.");
        }
        quittance.setStatut(StatutQuittance.PAYEE);
        quittance.setPayeeLe(jour);
    }

    /** Renonciation : tout est annulé. Résiliation : seules les périodes postérieures à la fin le sont. */
    @Transactional
    public void annulerApresFin(UUID contratId, LocalDate fin, boolean renonciation) {
        quittances.findByContratId(contratId).stream()
                .filter(q -> renonciation || !q.getPeriodeDebut().isBefore(fin))
                .filter(QuittanceService::aPayer) // un paiement reçu n'est pas annulé
                .forEach(q -> q.setStatut(StatutQuittance.ANNULEE));
    }

    /** Clé = contrat : contrat-service reçoit les évènements d'un même contrat dans l'ordre. */
    public void publier(String type, Quittance quittance, LocalDate jour) {
        publicateur.publier(Topics.QUITTANCES, type, quittance.getContratId().toString(),
                mapper.versEvenement(quittance, jour));
    }

    private static boolean aPayer(Quittance quittance) {
        return quittance.getStatut() != StatutQuittance.PAYEE && quittance.getStatut() != StatutQuittance.ANNULEE;
    }
}
