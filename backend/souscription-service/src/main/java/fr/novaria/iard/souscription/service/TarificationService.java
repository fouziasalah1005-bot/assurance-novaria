package fr.novaria.iard.souscription.service;

import fr.novaria.iard.souscription.dto.DemandeTarifDto;
import fr.novaria.iard.souscription.dto.FormuleDto;
import fr.novaria.iard.souscription.dto.LigneTarifDto;
import fr.novaria.iard.souscription.dto.RisqueAutoDto;
import fr.novaria.iard.souscription.dto.RisqueHabitationDto;
import fr.novaria.iard.souscription.dto.TarifDto;
import fr.novaria.iard.souscription.enums.Formule;
import fr.novaria.iard.souscription.enums.Occupation;
import fr.novaria.iard.souscription.enums.Produit;
import fr.novaria.iard.souscription.enums.TypeLogement;
import fr.novaria.iard.souscription.exception.SouscriptionRefuseeException;
import fr.novaria.iard.souscription.mapper.FormuleMapper;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.Period;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Moteur de tarification. Les montants et taux sont fictifs ; les mécanismes (bonus-malus, surprime novice
 * dégressive, refus de souscription) reprennent ceux du marché.
 */
@Service
@RequiredArgsConstructor
public class TarificationService {

    private static final Set<String> ZONES_DENSES = Set.of("06", "13", "69", "75", "92", "93", "94");
    private static final BigDecimal MALUS_MAXIMAL_ACCEPTE = new BigDecimal("1.50");
    private static final BigDecimal TAXE_AUTO = new BigDecimal("0.18");
    private static final BigDecimal TAXE_HABITATION = new BigDecimal("0.09");

    private final FormuleMapper formuleMapper;
    private final Clock horloge;

    public List<FormuleDto> formules() {
        return Arrays.stream(Formule.values()).map(formuleMapper::versDto).toList();
    }

    public TarifDto calculer(DemandeTarifDto demande) {
        Calcul calcul = demande.produit() == Produit.AUTO
                ? calculerAuto(demande.formule(), demande.auto())
                : calculerHabitation(demande.formule(), demande.habitation());
        BigDecimal tauxTaxe = demande.produit() == Produit.AUTO ? TAXE_AUTO : TAXE_HABITATION;

        calcul.multiplier("Frais de fractionnement", demande.fractionnement().getCoefficient());
        BigDecimal ht = calcul.total;
        BigDecimal taxes = arrondir(ht.multiply(tauxTaxe));
        int echeances = demande.fractionnement().getEcheancesParAn();
        // La prime annuelle est exactement la somme des échéances : pas d'écart d'arrondi facturé à l'assuré
        BigDecimal echeance = ht.add(taxes).divide(BigDecimal.valueOf(echeances), 2, RoundingMode.HALF_UP);
        BigDecimal ttc = echeance.multiply(BigDecimal.valueOf(echeances));
        return new TarifDto(ht, ttc.subtract(ht), ttc, echeance, echeances, demande.formule().getFranchise(),
                demande.formule().getGaranties(), calcul.lignes);
    }

    private Calcul calculerAuto(Formule formule, RisqueAutoDto r) {
        LocalDate aujourdhui = LocalDate.now(horloge);
        refuserSi(Period.between(r.dateNaissance(), aujourdhui).getYears() < 18,
                "CONDUCTEUR_MINEUR", "Le conducteur principal doit avoir au moins 18 ans.");
        refuserSi(r.datePermis().isBefore(r.dateNaissance().plusYears(17)),
                "DATE_PERMIS_INCOHERENTE", "Le permis ne peut pas avoir été obtenu avant 17 ans.");
        refuserSi(r.bonusMalus().compareTo(MALUS_MAXIMAL_ACCEPTE) > 0,
                "MALUS_TROP_ELEVE", "Votre malus dépasse 1,50 : nous ne pouvons pas vous proposer de contrat en ligne.");
        refuserSi(r.sinistresResponsables() >= 3,
                "SINISTRALITE_TROP_ELEVEE", "Trois sinistres responsables ou plus sur 36 mois : souscription refusée.");
        refuserNonPaiement(r.resiliePourNonPaiement());

        Calcul calcul = new Calcul("Base formule " + formule.getLibelle(), switch (formule) {
            case TIERS -> "320";
            case TIERS_PLUS -> "430";
            default -> "610";
        });
        calcul.multiplier("Puissance fiscale", coefficientPuissance(r.puissanceFiscale()));
        calcul.multiplier("Zone de circulation", zoneDense(r.codePostal()) ? "1.15" : "1.00");
        if (formule == Formule.TOUS_RISQUES) {
            BigDecimal excedent = r.valeur().subtract(BigDecimal.valueOf(15_000)).max(BigDecimal.ZERO);
            calcul.ajouter("Valeur du véhicule", excedent.multiply(new BigDecimal("0.012")));
        }
        calcul.multiplier("Conducteur novice", surprimeNovice(r.datePermis(), aujourdhui));
        calcul.multiplier("Bonus-malus", r.bonusMalus());
        return calcul;
    }

    private Calcul calculerHabitation(Formule formule, RisqueHabitationDto r) {
        refuserSi(r.surface() > 300, "SURFACE_HORS_CRITERES",
                "Au-delà de 300 m², une étude personnalisée par un conseiller est nécessaire.");
        refuserSi(r.sinistres() >= 4, "SINISTRALITE_TROP_ELEVEE",
                "Quatre sinistres ou plus sur 36 mois : souscription refusée.");
        refuserNonPaiement(r.resiliePourNonPaiement());

        BigDecimal prixM2 = new BigDecimal(switch (formule) {
            case ESSENTIEL -> "1.60";
            case CONFORT -> "2.20";
            default -> "3.00";
        });
        Calcul calcul = new Calcul("Base formule " + formule.getLibelle(), "60");
        calcul.ajouter("Surface du logement", prixM2.multiply(BigDecimal.valueOf(r.surface())));
        calcul.multiplier("Maison individuelle", r.typeLogement() == TypeLogement.MAISON ? "1.20" : "1.00");
        calcul.multiplier("Propriétaire occupant", r.occupation() == Occupation.PROPRIETAIRE ? "1.15" : "1.00");
        BigDecimal excedent = r.capitalMobilier().subtract(BigDecimal.valueOf(10_000)).max(BigDecimal.ZERO);
        calcul.ajouter("Capital mobilier au-delà de 10 000 €", excedent.multiply(new BigDecimal("0.0025")));
        calcul.multiplier("Sinistres des 36 derniers mois",
                BigDecimal.ONE.add(new BigDecimal("0.15").multiply(BigDecimal.valueOf(r.sinistres()))));
        calcul.multiplier("Alarme installée", r.alarme() ? "0.92" : "1.00");
        return calcul;
    }

    private static String coefficientPuissance(int chevaux) {
        if (chevaux <= 5) {
            return "0.95";
        }
        if (chevaux <= 7) {
            return "1.00";
        }
        return chevaux <= 10 ? "1.20" : "1.45";
    }

    /** Surprime de 100 % la 1re année de permis, divisée par deux chaque année, nulle après 3 ans. */
    static BigDecimal surprimeNovice(LocalDate datePermis, LocalDate aujourdhui) {
        return new BigDecimal(switch (Period.between(datePermis, aujourdhui).getYears()) {
            case 0 -> "2.00";
            case 1 -> "1.50";
            case 2 -> "1.25";
            default -> "1.00";
        });
    }

    private static boolean zoneDense(String codePostal) {
        return ZONES_DENSES.contains(codePostal.substring(0, 2));
    }

    private static void refuserNonPaiement(boolean resilie) {
        refuserSi(resilie, "RESILIE_NON_PAIEMENT",
                "Une résiliation pour non-paiement dans les 24 derniers mois empêche la souscription en ligne.");
    }

    private static void refuserSi(boolean condition, String code, String message) {
        if (condition) {
            throw new SouscriptionRefuseeException(code, message);
        }
    }

    private static BigDecimal arrondir(BigDecimal montant) {
        return montant.setScale(2, RoundingMode.HALF_UP);
    }

    /** Accumulateur : applique chaque critère et conserve son impact en euros pour l'explication du prix. */
    private static final class Calcul {
        private final List<LigneTarifDto> lignes = new ArrayList<>();
        private BigDecimal total = BigDecimal.ZERO;

        Calcul(String libelle, String base) {
            ajouter(libelle, new BigDecimal(base));
        }

        void ajouter(String libelle, BigDecimal montant) {
            BigDecimal impact = arrondir(montant);
            if (impact.signum() != 0) {
                total = total.add(impact);
                lignes.add(new LigneTarifDto(libelle, impact));
            }
        }

        void multiplier(String libelle, String coefficient) {
            multiplier(libelle, new BigDecimal(coefficient));
        }

        void multiplier(String libelle, BigDecimal coefficient) {
            ajouter(libelle, total.multiply(coefficient).subtract(total));
        }
    }
}
