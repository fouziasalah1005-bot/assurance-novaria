package fr.novaria.iard.quittance.demo;

import fr.novaria.iard.quittance.entity.ContratAFacturer;
import fr.novaria.iard.quittance.entity.Quittance;
import fr.novaria.iard.quittance.mapper.QuittanceMapper;
import fr.novaria.iard.quittance.repository.QuittanceRepository;
import fr.novaria.iard.quittance.service.QuittanceService;
import fr.novaria.iard.quittance.service.RelanceService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Quittances fictives, dont un impayé prêt à être suspendu au prochain traitement de relance. */
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "iard.demo", havingValue = "true")
public class DonneesDemo implements ApplicationRunner {

    private final QuittanceRepository quittances;
    private final QuittanceService service;
    private final RelanceService relances;
    private final QuittanceMapper mapper;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (quittances.count() > 0) {
            return;
        }
        LocalDate jour = LocalDate.now();
        LocalDate effetClaire = jour.minusMonths(14);
        for (int mois = 11; mois <= 14; mois++) {
            Quittance q = quittance(1, "a1000000-0000-4000-8000-000000000001", "Claire Martin", effetClaire, mois, "35.73");
            if (mois < 14) {
                service.solder(q, effetClaire.plusMonths(mois).plusDays(2));
            }
            publier(q, jour);
        }
        LocalDate effetKarim = jour.minusMonths(4);
        for (int mois = 0; mois <= 2; mois++) {
            Quittance q = quittance(3, "a1000000-0000-4000-8000-000000000002", "Karim Haddad", effetKarim, mois, "47.08");
            if (mois < 2) {
                service.solder(q, effetKarim.plusMonths(mois).plusDays(4));
            } else {
                relances.avancer(q, jour.minusDays(32));
            }
            publier(q, jour);
        }
    }

    private void publier(Quittance q, LocalDate jour) {
        quittances.save(q);
        String type = switch (q.getStatut()) {
            case PAYEE -> "QUITTANCE_PAYEE";
            case MISE_EN_DEMEURE -> "MISE_EN_DEMEURE";
            default -> "QUITTANCE_EMISE";
        };
        service.publier(type, q, jour);
    }

    private Quittance quittance(int rang, String assureId, String nom, LocalDate effet, int mois, String montant) {
        ContratAFacturer contrat = ContratAFacturer.builder()
                .id(UUID.fromString("c0000000-0000-4000-8000-00000000000" + rang))
                .numero("CTR-%d-%05d".formatted(effet.getYear(), rang)).assureId(assureId).nomAssure(nom)
                .montantEcheance(new BigDecimal(montant)).build();
        return mapper.versEntite(contrat, effet.plusMonths(mois), effet.plusMonths(mois + 1L).minusDays(1));
    }
}
