package com.example.backend.notification;

import com.example.backend.common.exception.ResourceNotFoundException;
import com.example.backend.notification.dto.NotificationDtos.NotificationPage;
import com.example.backend.notification.dto.NotificationDtos.NotificationResponse;
import com.example.backend.user.User;
import com.example.backend.user.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class NotificationService {
    private static final Sort NEWEST_FIRST = Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"));
    private final NotificationRepository notifications;
    private final UserRepository users;
    private final NotificationEmailService emailDelivery;

    public NotificationService(NotificationRepository notifications, UserRepository users, NotificationEmailService emailDelivery) {
        this.notifications = notifications;
        this.users = users;
        this.emailDelivery = emailDelivery;
    }

    @Transactional
    public Notification notifyUser(Long userId, NotificationType type, NotificationSeverity severity,
                                   String title, String message, String entityType, String entityId,
                                   String actionUrl, String metadata) {
        return notifyUser(userId, type, severity, title, message, entityType, entityId, actionUrl, metadata, null);
    }

    @Transactional
    public Notification notifyUser(Long userId, NotificationType type, NotificationSeverity severity,
                                   String title, String message, String entityType, String entityId,
                                   String actionUrl, String metadata, String deduplicationKey) {
        if (deduplicationKey != null && notifications.existsByDeduplicationKey(deduplicationKey)) return null;
        User user = users.findById(userId).orElseThrow(() -> new ResourceNotFoundException("Notification recipient not found."));
        Notification notification = new Notification();
        notification.setUser(user);
        notification.setType(type);
        notification.setSeverity(severity);
        notification.setTitle(title.trim());
        notification.setMessage(message.trim());
        notification.setEntityType(clean(entityType));
        notification.setEntityId(clean(entityId));
        notification.setActionUrl(clean(actionUrl));
        notification.setMetadata(clean(metadata));
        notification.setDeduplicationKey(clean(deduplicationKey));
        Notification saved = notifications.save(notification);
        emailDelivery.sendAfterCommit(user, saved);
        return saved;
    }

    @Transactional
    public void notifyActiveAdmins(NotificationType type, NotificationSeverity severity, String title,
                                   String message, String entityType, String entityId, String actionUrl,
                                   String metadata, String eventKey) {
        for (User admin : users.findActiveUsersByRoleName(com.example.backend.role.RoleName.ADMIN)) {
            notifyUser(admin.getId(), type, severity, title, message, entityType, entityId, actionUrl, metadata,
                    eventKey == null ? null : eventKey + ":admin:" + admin.getId());
        }
    }

    @Transactional(readOnly = true)
    public NotificationPage list(Long userId, NotificationReadStatus status, int page, int size) {
        PageRequest request = PageRequest.of(Math.max(0, page), Math.min(Math.max(size, 1), 100), NEWEST_FIRST);
        Page<Notification> rows = status == NotificationReadStatus.UNREAD
                ? notifications.findByUserIdAndReadAtIsNull(userId, request)
                : status == NotificationReadStatus.READ
                    ? notifications.findByUserIdAndReadAtIsNotNull(userId, request)
                    : notifications.findByUserId(userId, request);
        return NotificationPage.from(rows.map(this::response));
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> recent(Long userId) {
        return notifications.findTop8ByUserIdOrderByCreatedAtDescIdDesc(userId).stream().map(this::response).toList();
    }

    @Transactional(readOnly = true)
    public long unreadCount(Long userId) {
        return notifications.countByUserIdAndReadAtIsNull(userId);
    }

    @Transactional
    public NotificationResponse markRead(Long userId, Long id) {
        Notification notification = notifications.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found."));
        if (notification.getReadAt() == null) notification.setReadAt(Instant.now());
        return response(notification);
    }

    @Transactional
    public int markAllRead(Long userId) {
        return notifications.markAllRead(userId, Instant.now());
    }

    private NotificationResponse response(Notification n) {
        return new NotificationResponse(n.getId(), n.getType(), n.getSeverity(), n.getTitle(), n.getMessage(),
                n.getEntityType(), n.getEntityId(), n.getActionUrl(), n.getReadAt() != null, n.getReadAt(), n.getCreatedAt());
    }

    private String clean(String value) { return value == null || value.isBlank() ? null : value.trim(); }
}
