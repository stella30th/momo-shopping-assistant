package com.momoassistant.notification.service;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.momoassistant.common.web.NotFoundException;
import com.momoassistant.notification.domain.Notification;
import com.momoassistant.notification.domain.NotificationType;
import com.momoassistant.notification.repository.NotificationRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notifications;

    /** What to raise; {@code milestone} separates repeats of the same reminder (e.g. each due date). */
    public record Draft(NotificationType type, String title, String body, String refType, Long refId, String milestone) {}

    /**
     * Creates the notification unless one with the same key already exists.
     * Key = user:type:ref:milestone (spec 6.3); prefixed with the user since the column is globally unique.
     *
     * @return true when a new notification was created
     */
    @Transactional
    public boolean raise(long userId, LocalDate on, Draft d) {
        String key = userId + ":" + d.type() + ":" + d.refType() + "-" + d.refId() + ":" + d.milestone();
        if (notifications.existsByDedupeKey(key)) {
            return false;
        }
        notifications.save(Notification.builder()
                .userId(userId)
                .type(d.type())
                .title(d.title())
                .body(d.body())
                .refType(d.refType())
                .refId(d.refId())
                .dedupeKey(key)
                .notifyOn(on)
                .build());
        return true;
    }

    @Transactional(readOnly = true)
    public List<Notification> list(long userId, int limit) {
        return notifications.findByUserIdOrderByNotifyOnDescIdDesc(userId, PageRequest.of(0, limit));
    }

    @Transactional(readOnly = true)
    public long unreadCount(long userId) {
        return notifications.countByUserIdAndReadAtIsNull(userId);
    }

    @Transactional
    public Notification markRead(long userId, long id) {
        Notification n = notifications.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy thông báo"));
        n.markRead();
        return n;
    }

    @Transactional
    public int markAllRead(long userId) {
        return notifications.markAllRead(userId, OffsetDateTime.now());
    }
}
