package fr.novaria.iard.communication.service;

import fr.novaria.iard.commun.dto.ContratEvenement;
import fr.novaria.iard.commun.dto.DemandeNotification;
import fr.novaria.iard.commun.dto.Evenement;
import fr.novaria.iard.commun.dto.QuittanceEvenement;
import fr.novaria.iard.commun.dto.SinistreEvenement;
import fr.novaria.iard.commun.kafka.LecteurEvenements;
import fr.novaria.iard.communication.dto.MessageRecuDto;
import fr.novaria.iard.communication.entity.Dossier;
import fr.novaria.iard.communication.entity.Notification;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Traduit chaque évènement métier en notification lisible, et tient à jour le journal et les dossiers. */
@Service
@RequiredArgsConstructor
public class EvenementService {

    private final LecteurEvenements lecteur;
    private final JournalService journal;
    private final DossierService dossiers;
    private final NotificationService notifications;

    @Transactional
    public void traiterContrat(MessageRecuDto message) {
        Evenement e = message.evenement();
        if (!journal.journaliser(message, e.donnees().toString())) {
            return;
        }
        ContratEvenement c = lecteur.donnees(e, ContratEvenement.class);
        dossier(c.numero(), "CONTRAT", c.assureId(), c.objetAssure(), c.statut(), e.date());
        String lien = "/contrats/" + c.contratId();
        switch (e.type()) {
            case "CONTRAT_SOUSCRIT" -> {
                notifier(e, c.assureId(), "Contrat " + c.numero() + " actif",
                        "Votre contrat « " + c.objetAssure() + " » prend effet le " + jour(c.dateEffet()) + ".", lien);
                notifier(e, Notification.GESTIONNAIRES, "Nouveau contrat " + c.numero(),
                        c.nomAssure() + " a souscrit : " + c.objetAssure() + ".", lien);
            }
            case "CONTRAT_MODIFIE" -> {
                String texte = c.objetAssure() + ". Les prochaines échéances seront de "
                        + String.format(Locale.FRENCH, "%.2f", c.montantEcheance()) + " €.";
                notifier(e, c.assureId(), "Contrat " + c.numero() + " modifié", texte, lien);
                notifier(e, Notification.GESTIONNAIRES, "Avenant au contrat " + c.numero(), c.nomAssure() + ". " + texte, lien);
            }
            case "CONTRAT_SUSPENDU" -> notifier(e, c.assureId(), "Garanties suspendues",
                    "Votre contrat " + c.numero() + " ne vous couvre plus. Réglez l'échéance impayée pour le rétablir.",
                    "/quittances");
            case "CONTRAT_REACTIVE" -> notifier(e, c.assureId(), "Garanties rétablies",
                    "Votre contrat " + c.numero() + " vous couvre de nouveau.", lien);
            case "CONTRAT_RESILIE" -> {
                String texte = "Le contrat " + c.numero() + " prend fin le " + jour(c.dateFin()) + ".";
                notifier(e, c.assureId(), "Fin de contrat enregistrée", texte, lien);
                notifier(e, Notification.GESTIONNAIRES, "Fin de contrat " + c.numero(), c.nomAssure() + ". " + texte, lien);
            }
            default -> { /* journalisé seulement */ }
        }
    }

    @Transactional
    public void traiterSinistre(MessageRecuDto message) {
        Evenement e = message.evenement();
        if (!journal.journaliser(message, e.donnees().toString())) {
            return;
        }
        SinistreEvenement s = lecteur.donnees(e, SinistreEvenement.class);
        dossier(s.numero(), "SINISTRE", s.assureId(), s.type(), s.statut(), e.date());
        String lien = "/sinistres/" + s.sinistreId();
        String suite = s.commentaire() == null || s.commentaire().isBlank() ? "" : " " + s.commentaire();
        switch (e.type()) {
            case "SINISTRE_DECLARE" -> {
                notifier(e, s.assureId(), "Déclaration " + s.numero() + " reçue",
                        "Un gestionnaire va étudier votre dossier (" + s.type().toLowerCase(Locale.FRENCH) + ").", lien);
                notifier(e, Notification.GESTIONNAIRES, "Nouveau sinistre " + s.numero(), s.nomAssure() + " : " + s.type()
                        + (s.garantieAcquise() ? "." : ". Garantie a priori non acquise."), lien);
            }
            case "SINISTRE_EN_INSTRUCTION" -> notifier(e, s.assureId(), "Sinistre " + s.numero() + " en cours d'étude",
                    "Un gestionnaire a pris en charge votre dossier." + suite, lien);
            case "SINISTRE_EXPERTISE" -> notifier(e, s.assureId(), "Expertise demandée",
                    "Un expert va évaluer les dommages du dossier " + s.numero() + "." + suite, lien);
            case "SINISTRE_ACCEPTE" -> notifier(e, s.assureId(), "Sinistre " + s.numero() + " accepté",
                    "Indemnité prévue : " + euros(s.montantIndemnise()) + "." + suite, lien);
            case "SINISTRE_REFUSE" -> notifier(e, s.assureId(), "Sinistre " + s.numero() + " refusé",
                    "Motif :" + suite, lien);
            case "SINISTRE_INDEMNISE" -> notifier(e, s.assureId(), "Indemnité versée",
                    euros(s.montantIndemnise()) + " pour le dossier " + s.numero() + ".", lien);
            default -> { /* journalisé seulement */ }
        }
    }

    @Transactional
    public void traiterQuittance(MessageRecuDto message) {
        Evenement e = message.evenement();
        if (!journal.journaliser(message, e.donnees().toString())) {
            return;
        }
        QuittanceEvenement q = lecteur.donnees(e, QuittanceEvenement.class);
        dossier(q.numero(), "QUITTANCE", q.assureId(),
                euros(q.montant()) + ", échéance du " + jour(q.dateEcheance()), q.statut(), e.date());
        String montant = euros(q.montant()) + " pour le contrat " + q.numeroContrat();
        switch (e.type()) {
            case "QUITTANCE_EMISE" -> notifier(e, q.assureId(), "Appel de cotisation",
                    montant + ", à régler à partir du " + jour(q.dateEcheance()) + ".", "/quittances");
            case "QUITTANCE_PAYEE" -> notifier(e, q.assureId(), "Paiement reçu", montant + ".", "/quittances");
            case "MISE_EN_DEMEURE" -> notifier(e, q.assureId(), "Mise en demeure",
                    montant + " reste impayé. Sans règlement sous 30 jours, vos garanties seront suspendues.",
                    "/quittances");
            case "GARANTIES_SUSPENDUES" -> notifier(e, Notification.GESTIONNAIRES, "Suspension pour impayé",
                    q.nomAssure() + " : " + montant + ".", "/contrats/" + q.contratId());
            default -> { /* journalisé seulement */ }
        }
    }

    @Transactional
    public void traiterDemande(MessageRecuDto message) {
        Evenement e = message.evenement();
        // Le code de signature est confidentiel : il n'est pas recopié dans le journal
        if (journal.journaliser(message, "{\"contenu\":\"masqué (code confidentiel)\"}")) {
            DemandeNotification d = lecteur.donnees(e, DemandeNotification.class);
            notifier(e, d.assureId(), d.titre(), d.message(), d.lien());
        }
    }

    private void dossier(String reference, String nature, String assureId, String libelle, String statut, Instant date) {
        dossiers.actualiser(new Dossier(reference, nature, assureId, libelle, statut, date));
    }

    private void notifier(Evenement e, String destinataire, String titre, String texte, String lien) {
        notifications.notifier(e, destinataire, titre, texte, lien);
    }

    private static String euros(BigDecimal montant) {
        return montant == null ? "" : String.format(Locale.FRENCH, "%,.2f €", montant);
    }

    private static String jour(LocalDate date) {
        return date == null ? "" : date.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
    }
}
