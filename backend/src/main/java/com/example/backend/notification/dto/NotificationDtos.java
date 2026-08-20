package com.example.backend.notification.dto;

import com.example.backend.notification.NotificationSeverity;
import com.example.backend.notification.NotificationType;
import org.springframework.data.domain.Page;

import java.time.Instant;
import java.util.List;

public final class NotificationDtos {
    private NotificationDtos() {}

    public record NotificationResponse(
            Long id,
            NotificationType type,
            NotificationSeverity severity,
            String title,
            String message,
            String entityType,
            String entityId,
            String actionUrl,
            boolean read,
            Instant readAt,
            Instant createdAt
    ) {}

    public record NotificationPage(
            List<NotificationResponse> content,
            int page,
            int size,
            long totalElements,
            int totalPages
    ) {
        public static NotificationPage from(Page<NotificationResponse> page) {
            return new NotificationPage(page.getContent(), page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages());
        }
    }

    public record UnreadCountResponse(long count) {}
}
