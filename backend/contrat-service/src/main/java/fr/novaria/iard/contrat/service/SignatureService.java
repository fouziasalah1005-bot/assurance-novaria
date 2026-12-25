package fr.novaria.iard.contrat.service;

import fr.novaria.iard.commun.dto.DemandeNotification;
import fr.novaria.iard.commun.exception.RegleMetierException;
import fr.novaria.iard.commun.kafka.PublicateurEvenements;
import fr.novaria.iard.commun.kafka.Topics;
import fr.novaria.iard.contrat.entity.CodeSignature;
import fr.novaria.iard.contrat.entity.Contrat;
import fr.novaria.iard.contrat.exception.SignatureInvalideException;
import fr.novaria.iard.contrat.repository.CodeSignatureRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Signature électronique simulée : code à 6 chiffres, valable 10 minutes et 3 essais, puis empreinte SHA-256
 * des éléments signés. En production, cette classe serait remplacée par un prestataire qualifié eIDAS.
 */
@Service
@RequiredArgsConstructor
public class SignatureService {

    private static final Duration VALIDITE = Duration.ofMinutes(10);
    private static final int TENTATIVES_MAX = 3;

    private final CodeSignatureRepository codes;
    private final CycleVieContratService cycleVie;
    private final PublicateurEvenements publicateur;
    private final Clock horloge;
    private final SecureRandom alea = new SecureRandom();
    private final PasswordEncoder encodeur = new BCryptPasswordEncoder();

    @Transactional
    public void envoyerCode(Contrat contrat) {
        cycleVie.verifierASigner(contrat);
        String code = "%06d".formatted(alea.nextInt(1_000_000));
        codes.save(CodeSignature.builder().contratId(contrat.getId()).empreinte(encodeur.encode(code))
                .expireLe(horloge.instant().plus(VALIDITE)).build());
        publicateur.publier(Topics.NOTIFICATIONS, "CODE_SIGNATURE", contrat.getAssureId(), new DemandeNotification(
                contrat.getAssureId(), "Code de signature : " + code,
                "Saisissez ce code pour signer le contrat " + contrat.getNumero() + ". Il expire dans 10 minutes.",
                "/contrats/" + contrat.getId()));
    }

    /** L'échec est enregistré même si une erreur est renvoyée : sinon la limite d'essais serait sans effet. */
    @Transactional(noRollbackFor = RegleMetierException.class)
    public void signer(Contrat contrat, String code) {
        cycleVie.verifierASigner(contrat);
        Instant instant = horloge.instant();
        CodeSignature attendu = codes.verrouiller(contrat.getId())
                .filter(c -> c.getTentatives() < TENTATIVES_MAX && instant.isBefore(c.getExpireLe()))
                .orElseThrow(() -> new SignatureInvalideException("CODE_EXPIRE",
                        "Ce code n'est plus valable. Demandez-en un nouveau."));
        if (!encodeur.matches(code, attendu.getEmpreinte())) {
            attendu.setTentatives(attendu.getTentatives() + 1);
            int reste = TENTATIVES_MAX - attendu.getTentatives();
            throw new SignatureInvalideException("CODE_INCORRECT", reste > 0
                    ? "Code incorrect. Il vous reste %d essai(s).".formatted(reste)
                    : "Code incorrect. Demandez un nouveau code.");
        }
        cycleVie.activer(contrat, instant, empreinte(contrat, instant));
        codes.delete(attendu);
    }

    static String empreinte(Contrat c, Instant instant) {
        String contenu = String.join("|", c.getNumero(), c.getAssureId(), c.getFormule(), c.getObjetAssure(),
                c.getPrimeTtc().toPlainString(), instant.toString());
        try {
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(contenu.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
