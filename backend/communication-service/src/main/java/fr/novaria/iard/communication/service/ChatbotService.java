package fr.novaria.iard.communication.service;

import fr.novaria.iard.commun.securite.Utilisateur;
import fr.novaria.iard.communication.dto.IntentionDto;
import fr.novaria.iard.communication.dto.ReponseChatbotDto;
import fr.novaria.iard.communication.entity.Dossier;
import fr.novaria.iard.communication.repository.DossierRepository;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ChatbotService {

    private static final Pattern REFERENCE = Pattern.compile("(SIN|CTR|QUI)-[0-9-]{6,20}");
    private static final List<String> SUGGESTIONS = List.of(
            "Où en est mon sinistre ?", "Comment résilier ?", "C'est quoi une franchise ?");
    private static final Map<String, String> STATUTS = Map.ofEntries(
            Map.entry("ACTIF", "actif"), Map.entry("SUSPENDU", "suspendu pour impayé"),
            Map.entry("RESILIE", "terminé"), Map.entry("DECLARE", "déclaré, en attente d'un gestionnaire"),
            Map.entry("EN_INSTRUCTION", "en cours d'étude"), Map.entry("EXPERTISE", "en cours d'expertise"),
            Map.entry("ACCEPTE", "accepté, versement à venir"), Map.entry("REFUSE", "refusé"),
            Map.entry("INDEMNISE", "indemnisé"), Map.entry("EMISE", "à payer"),
            Map.entry("MISE_EN_DEMEURE", "impayée, mise en demeure envoyée"),
            Map.entry("GARANTIES_SUSPENDUES", "impayée, garanties suspendues"),
            Map.entry("RESILIATION", "impayée, contrat résilié"), Map.entry("PAYEE", "payée"),
            Map.entry("ANNULEE", "annulée"));

    private final AnalyseurIntention analyseur;
    private final DossierRepository dossiers;

    public ReponseChatbotDto repondre(String question, Utilisateur utilisateur) {
        Matcher reference = REFERENCE.matcher(question.toUpperCase(Locale.ROOT));
        if (reference.find()) {
            return dossierPrecis(reference.group(), utilisateur);
        }
        return analyseur.reconnaitre(question)
                .map(r -> new ReponseChatbotDto(texte(r.intention(), utilisateur), r.intention().code(),
                        Math.round(r.confiance() * 100) / 100.0, r.intention().action(), List.of()))
                .orElseGet(() -> new ReponseChatbotDto("Je n'ai pas compris votre question. Reformulez-la ou choisissez un sujet :",
                        "INCONNUE", 0, null, SUGGESTIONS));
    }

    private ReponseChatbotDto dossierPrecis(String reference, Utilisateur utilisateur) {
        return dossiers.findById(reference)
                .filter(d -> utilisateur.peutConsulter(d.getAssureId()))
                .map(d -> new ReponseChatbotDto("Dossier " + ligne(d) + ".", "DOSSIER", 1, null, List.of()))
                .orElseGet(() -> new ReponseChatbotDto("Je ne trouve pas le dossier " + reference + " dans votre espace.",
                        "DOSSIER_INTROUVABLE", 1, null, SUGGESTIONS));
    }

    private String texte(IntentionDto intention, Utilisateur u) {
        return switch (intention.code()) {
            case "MES_CONTRATS" -> liste("CONTRAT", u, List.of(), "Vos contrats :", "Vous n'avez pas encore de contrat.");
            case "MES_SINISTRES" -> liste("SINISTRE", u, List.of(), "Vos sinistres :", "Vous n'avez aucun sinistre déclaré.");
            case "MES_PAIEMENTS" -> liste("QUITTANCE", u, List.of("PAYEE", "ANNULEE"), "Il vous reste à régler :",
                    "Vous êtes à jour : aucune cotisation à payer.");
            default -> intention.reponse();
        };
    }

    private String liste(String nature, Utilisateur u, List<String> exclus, String titre, String vide) {
        if (u.gestionnaire()) {
            return "En tant que gestionnaire, donnez-moi une référence de dossier, par exemple SIN-2026-00001.";
        }
        List<Dossier> trouves = dossiers.findByAssureIdAndNatureOrderByMajLeDesc(u.id(), nature).stream()
                .filter(d -> !exclus.contains(d.getStatut())).limit(5).toList();
        return trouves.isEmpty() ? vide
                : titre + "\n" + trouves.stream().map(d -> "• " + ligne(d)).collect(Collectors.joining("\n"));
    }

    private static String ligne(Dossier d) {
        return "%s (%s) : %s".formatted(d.getReference(), d.getLibelle(),
                STATUTS.getOrDefault(d.getStatut(), d.getStatut().toLowerCase(Locale.FRENCH)));
    }
}
