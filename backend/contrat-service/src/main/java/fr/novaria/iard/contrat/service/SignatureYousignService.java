package fr.novaria.iard.contrat.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import fr.novaria.iard.commun.exception.RessourceIntrouvableException;
import fr.novaria.iard.commun.exception.ServiceIndisponibleException;
import fr.novaria.iard.commun.securite.Utilisateur;
import fr.novaria.iard.contrat.client.YousignClient;
import fr.novaria.iard.contrat.config.YousignProprietes;
import fr.novaria.iard.contrat.dto.DemandeYousignDto;
import fr.novaria.iard.contrat.dto.LienSignatureDto;
import fr.novaria.iard.contrat.dto.WebhookYousignDto;
import fr.novaria.iard.contrat.entity.Contrat;
import fr.novaria.iard.contrat.entity.DemandeSignature;
import fr.novaria.iard.contrat.enums.StatutDemandeSignature;
import fr.novaria.iard.contrat.exception.ActionContratImpossibleException;
import fr.novaria.iard.contrat.exception.WebhookRefuseException;
import fr.novaria.iard.contrat.repository.DemandeSignatureRepository;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * Signature confiée à Yousign. Le retour de l'assuré dans l'application ne prouve rien :
 * seul le webhook, dont l'origine est vérifiée, active le contrat.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SignatureYousignService {

    private static final Duration VALIDITE = Duration.ofDays(7);

    private final DemandeSignatureRepository demandes;
    private final ContratService contrats;
    private final CycleVieContratService cycleVie;
    private final PdfContratService pdf;
    private final YousignClient yousign;
    private final YousignProprietes proprietes;
    private final ObjectMapper json;
    private final Clock horloge;

    /** Sans @Transactional : aucune connexion à la base n'est retenue pendant les appels à Yousign. */
    public LienSignatureDto demander(UUID contratId, Utilisateur assure) {
        if (!proprietes.actif()) {
            throw new ActionContratImpossibleException("YOUSIGN_INACTIF", "Ce contrat se signe avec le code reçu.");
        }
        Contrat contrat = contrats.charger(contratId, assure);
        cycleVie.verifierASigner(contrat);
        Instant instant = horloge.instant();
        DemandeSignature demande = demandes.findFirstByContratIdAndStatutAndExpireLeAfterOrderByCreeLeDesc(
                        contratId, StatutDemandeSignature.EN_COURS, instant)
                .orElseGet(() -> creer(contrat, assure, instant));
        return new LienSignatureDto(demande.getLien(), demande.getExpireLe());
    }

    private DemandeSignature creer(Contrat contrat, Utilisateur assure, Instant instant) {
        byte[] document = pdf.generer(contrat);
        String empreinte = HexFormat.of().formatHex(sha256(document));
        // PostgreSQL garde les microsecondes, pas les nanosecondes
        Instant expireLe = instant.plus(VALIDITE).truncatedTo(ChronoUnit.SECONDS);
        DemandeYousignDto cree = yousign.demanderSignature("Contrat " + contrat.getNumero(), contrat.getId(), expireLe,
                document, signataire(contrat, assure), proprietes.urlRetour() + "/" + contrat.getId() + "?signature=retour");
        if (!empreinte.equals(cree.empreinteDocument())) {
            throw new ServiceIndisponibleException("Le document à signer a été altéré pendant l'envoi. Réessayez.",
                    new IllegalStateException("Empreinte différente chez Yousign, demande " + cree.demandeId()));
        }
        return demandes.save(DemandeSignature.builder().id(cree.demandeId()).contratId(contrat.getId())
                .documentId(cree.documentId()).lien(cree.lien()).empreinte(empreinte)
                .statut(StatutDemandeSignature.EN_COURS).creeLe(instant).expireLe(expireLe).build());
    }

    /** Yousign renvoie un webhook sans réponse correcte : un évènement déjà traité est donc ignoré sans erreur. */
    @Transactional
    public void recevoir(byte[] corps, String signature) {
        verifierOrigine(corps, signature);
        WebhookYousignDto evenement = lire(corps);
        WebhookYousignDto.Demande recue = evenement.data().signatureRequest();
        DemandeSignature demande = demandes.verrouiller(recue.id()).orElse(null);
        if (demande == null || demande.getStatut() != StatutDemandeSignature.EN_COURS) {
            log.info("Webhook {} ignoré : demande {} inconnue ou déjà traitée", evenement.eventId(), recue.id());
            return;
        }
        switch (evenement.eventName()) {
            case "signature_request.done" -> {
                demande.setStatut(StatutDemandeSignature.SIGNEE);
                contrats.activerApresSignature(demande.getContratId(), demande.getEmpreinte(),
                        recue.completedAt() == null ? horloge.instant() : recue.completedAt().toInstant());
            }
            case "signature_request.declined" -> demande.setStatut(StatutDemandeSignature.REFUSEE);
            case "signature_request.expired" -> demande.setStatut(StatutDemandeSignature.EXPIREE);
            default -> log.info("Webhook {} sans effet : {}", evenement.eventId(), evenement.eventName());
        }
    }

    public byte[] documentSigne(UUID contratId, Utilisateur utilisateur) {
        contrats.charger(contratId, utilisateur);
        DemandeSignature demande = demandes.findFirstByContratIdAndStatut(contratId, StatutDemandeSignature.SIGNEE)
                .orElseThrow(() -> new RessourceIntrouvableException("Document signé du contrat", contratId));
        return yousign.telecharger(demande.getId(), demande.getDocumentId());
    }

    /** HMAC-SHA256 du corps brut, avec le secret partagé : seul Yousign peut produire cette valeur. */
    private void verifierOrigine(byte[] corps, String recue) {
        if (!proprietes.actif() || recue == null
                || !MessageDigest.isEqual(signer(corps, proprietes.secretWebhook()).getBytes(StandardCharsets.UTF_8),
                        recue.getBytes(StandardCharsets.UTF_8))) {
            throw new WebhookRefuseException(HttpStatus.UNAUTHORIZED, "Signature du webhook absente ou incorrecte.");
        }
    }

    static String signer(byte[] corps, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return "sha256=" + HexFormat.of().formatHex(mac.doFinal(corps));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    private WebhookYousignDto lire(byte[] corps) {
        try {
            WebhookYousignDto evenement = json.readValue(corps, WebhookYousignDto.class);
            if (evenement != null && evenement.eventName() != null && evenement.data() != null
                    && evenement.data().signatureRequest() != null && evenement.data().signatureRequest().id() != null) {
                return evenement;
            }
        } catch (JsonProcessingException e) {
            log.warn("Webhook Yousign illisible : {}", e.getOriginalMessage());
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        throw new WebhookRefuseException(HttpStatus.BAD_REQUEST, "Contenu du webhook illisible.");
    }

    /** Keycloak transmet « Prénom Nom » en un seul champ ; Yousign demande les deux séparément. */
    private static YousignClient.Signataire signataire(Contrat contrat, Utilisateur assure) {
        if (!StringUtils.hasText(assure.email())) {
            throw new ActionContratImpossibleException("EMAIL_ABSENT",
                    "Ajoutez une adresse e-mail à votre compte : le code de signature y est envoyé.");
        }
        String[] noms = contrat.getNomAssure().trim().split("\\s+", 2);
        return new YousignClient.Signataire(noms[0], noms.length > 1 ? noms[1] : noms[0], assure.email());
    }

    private static byte[] sha256(byte[] contenu) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(contenu);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}
