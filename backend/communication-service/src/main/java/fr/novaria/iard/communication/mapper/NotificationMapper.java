package fr.novaria.iard.communication.mapper;

import fr.novaria.iard.communication.dto.NotificationDto;
import fr.novaria.iard.communication.entity.Notification;
import org.springframework.stereotype.Component;

@Component
public class NotificationMapper {

    public NotificationDto versDto(Notification n) {
        return new NotificationDto(n.getId(), n.getTitre(), n.getMessage(), n.getLien(), n.isLue(), n.getCreeLe());
    }
}
