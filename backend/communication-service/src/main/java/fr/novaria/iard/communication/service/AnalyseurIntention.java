package fr.novaria.iard.communication.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import fr.novaria.iard.communication.dto.IntentionDto;
import fr.novaria.iard.communication.dto.IntentionReconnueDto;
import java.io.IOException;
import java.text.Normalizer;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

/**
 * Reconnaît l'intention d'une question par similarité avec les phrases d'exemple de chatbot.json.
 * Chaque mot est pondéré par sa rareté : « franchise » compte plus que « contrat ».
 * Aucun service externe : les questions des assurés ne quittent pas l'application.
 */
@Service
public class AnalyseurIntention {

    private static final double SEUIL = 0.45;
    private static final Set<String> MOTS_VIDES = Set.of("le", "la", "les", "un", "une", "des", "de", "du", "au", "aux",
            "je", "tu", "il", "on", "me", "ma", "mon", "mes", "est", "et", "ce", "que", "qui", "quoi", "quel", "quelle",
            "quels", "quelles", "pour", "sur", "en", "ai", "ete", "eu", "suis", "sont", "vous", "votre", "vos", "avec",
            "dans", "si", "ne", "pas", "se", "par", "comment", "faire", "veux", "voudrais", "puis", "peux", "ou", "bien");

    private static final Set<String> POLITESSE = Set.of("bonjou", "bonsoi", "salut", "coucou", "merci");

    private final List<IntentionDto> intentions;
    private final Map<String, Double> poids = new HashMap<>();

    public AnalyseurIntention(ObjectMapper json) throws IOException {
        try (var flux = new ClassPathResource("chatbot.json").getInputStream()) {
            intentions = json.readValue(flux, new TypeReference<>() { });
        }
        Map<String, Integer> frequences = new HashMap<>();
        for (IntentionDto intention : intentions) {
            Set<String> mots = new HashSet<>();
            intention.exemples().forEach(e -> mots.addAll(mots(e)));
            mots.forEach(m -> frequences.merge(m, 1, Integer::sum));
        }
        frequences.forEach((mot, n) -> poids.put(mot, Math.log(1 + (double) intentions.size() / n)));
    }

    public Optional<IntentionReconnueDto> reconnaitre(String question) {
        Set<String> mots = mots(question);
        // Les mots inconnus sont ignorés, mais une question sans aucun mot connu reste sans réponse
        Set<String> connus = mots.stream().filter(poids::containsKey).collect(Collectors.toSet());
        // « Bonjour, j'ai eu un accident » : la politesse ne doit pas masquer la vraie question
        if (connus.size() > 1) {
            connus.removeAll(POLITESSE);
        }
        IntentionReconnueDto meilleur = null;
        for (IntentionDto intention : intentions) {
            for (String exemple : intention.exemples()) {
                double score = similarite(connus, mots(exemple));
                if (meilleur == null || score > meilleur.confiance()) {
                    meilleur = new IntentionReconnueDto(intention, score);
                }
            }
        }
        return Optional.ofNullable(meilleur).filter(r -> r.confiance() >= SEUIL);
    }

    private double similarite(Set<String> a, Set<String> b) {
        double commun = a.stream().filter(b::contains).mapToDouble(m -> Math.pow(poids.get(m), 2)).sum();
        return commun == 0 ? 0 : commun / (norme(a) * norme(b));
    }

    private double norme(Set<String> mots) {
        return Math.sqrt(mots.stream().mapToDouble(m -> Math.pow(poids.getOrDefault(m, 0.0), 2)).sum());
    }

    /** Minuscules, sans accents, sans mots vides, avec une troncature légère (sinistres → sinist). */
    static Set<String> mots(String texte) {
        String normalise = Normalizer.normalize(texte.toLowerCase(Locale.FRENCH), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").replace("œ", "oe");
        return Arrays.stream(normalise.split("[^a-z0-9]+"))
                .filter(m -> m.length() > 1 && !MOTS_VIDES.contains(m))
                .map(m -> m.length() > 6 ? m.substring(0, 6) : m.replaceAll("s$", ""))
                .collect(Collectors.toSet());
    }
}
