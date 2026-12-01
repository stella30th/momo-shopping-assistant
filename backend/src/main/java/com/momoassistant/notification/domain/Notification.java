package com.momoassistant.notification.domain;

import java.time.LocalDate;
import java.time.OffsetDateTime;

import com.momoassistant.common.persistence.BaseEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "notifications")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Notification extends BaseEntity {

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private NotificationType type;

    @Column(nullable = false)
    private String title;

    private String body;

    @Column(name = "ref_type")
    private String refType;

    @Column(name = "ref_id")
    private Long refId;

    /** Unique across the table; makes the daily job safe to replay. */
    @Column(name = "dedupe_key", nullable = false, unique = true)
    private String dedupeKey;

    /** App date (AppClock) the notice was raised on. */
    @Column(name = "notify_on", nullable = false)
    private LocalDate notifyOn;

    @Column(name = "read_at")
    private OffsetDateTime readAt;

    @Builder
    public Notification(Long userId, NotificationType type, String title, String body, String refType, Long refId,
            String dedupeKey, LocalDate notifyOn) {
        this.userId = userId;
        this.type = type;
        this.title = title;
        this.body = body;
        this.refType = refType;
        this.refId = refId;
        this.dedupeKey = dedupeKey;
        this.notifyOn = notifyOn;
    }

    public boolean isRead() {
        return readAt != null;
    }

    public void markRead() {
        if (readAt == null) {
            readAt = OffsetDateTime.now();
        }
    }
}
