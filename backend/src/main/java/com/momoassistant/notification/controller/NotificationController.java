package com.momoassistant.notification.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.momoassistant.common.security.CurrentUser;
import com.momoassistant.notification.dto.NotificationDtos.NotificationDto;
import com.momoassistant.notification.dto.NotificationDtos.UnreadCount;
import com.momoassistant.notification.service.NotificationService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notifications;

    @GetMapping
    public List<NotificationDto> list(@RequestParam(defaultValue = "100") int limit) {
        int capped = Math.max(1, Math.min(limit, 200));
        return notifications.list(CurrentUser.id(), capped).stream().map(NotificationDto::of).toList();
    }

    @GetMapping("/unread-count")
    public UnreadCount unreadCount() {
        return new UnreadCount(notifications.unreadCount(CurrentUser.id()));
    }

    @PostMapping("/{id}/read")
    public NotificationDto read(@PathVariable long id) {
        return NotificationDto.of(notifications.markRead(CurrentUser.id(), id));
    }

    @PostMapping("/read-all")
    public UnreadCount readAll() {
        notifications.markAllRead(CurrentUser.id());
        return new UnreadCount(0);
    }
}
