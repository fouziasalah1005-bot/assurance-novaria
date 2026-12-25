package fr.novaria.iard.communication.service;

import fr.novaria.iard.commun.dto.Evenement;
import fr.novaria.iard.commun.securite.Utilisateur;
import fr.novaria.iard.communication.dto.NotificationDto;
import fr.novaria.iard.communication.entity.Notification;
import fr.novaria.iard.communication.mapper.NotificationMapper;
import fr.novaria.iard.communication.repository.NotificationRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notifications;
    private final NotificationMapper mapper;

    @Transactional(readOnly = true)
    public List<NotificationDto> lister(Utilisateur utilisateur) {
        return notifications.findTop30ByDestinataireOrderByCreeLeDescIdDesc(destinataire(utilisateur)).stream()
                .map(mapper::versDto).toList();
    }

    @Transactional
    public void marquerLues(Utilisateur utilisateur) {
        notifications.toutMarquerLu(destinataire(utilisateur));
    }

    @Transactional
    public void notifier(Evenement e, String destinataire, String titre, String texte, String lien) {
        notifications.save(new Notification(e.id(), destinataire, titre, texte.strip(), lien, e.date()));
    }

    /** Les gestionnaires partagent une même boîte de notifications. */
    private static String destinataire(Utilisateur utilisateur) {
        return utilisateur.gestionnaire() ? Notification.GESTIONNAIRES : utilisateur.id();
    }
}
