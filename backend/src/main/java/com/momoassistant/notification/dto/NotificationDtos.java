package com.momoassistant.notification.dto;

import java.time.LocalDate;

import com.momoassistant.notification.domain.Notification;
import com.momoassistant.notification.domain.NotificationType;

public final class NotificationDtos {

    private NotificationDtos() {}

    public record NotificationDto(long id, NotificationType type, String title, String body, String refType,
            Long refId, LocalDate notifyOn, boolean read) {

        public static NotificationDto of(Notification n) {
            return new NotificationDto(n.getId(), n.getType(), n.getTitle(), n.getBody(), n.getRefType(),
                    n.getRefId(), n.getNotifyOn(), n.isRead());
        }
    }

    public record UnreadCount(long count) {}
}
