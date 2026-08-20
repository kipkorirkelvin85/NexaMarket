package com.example.backend.notification;

import com.example.backend.notification.dto.NotificationDtos.NotificationPage;
import com.example.backend.notification.dto.NotificationDtos.NotificationResponse;
import com.example.backend.notification.dto.NotificationDtos.UnreadCountResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationController {
    private final NotificationService service;

    public NotificationController(NotificationService service) { this.service = service; }

    @GetMapping
    public NotificationPage list(@AuthenticationPrincipal Jwt jwt,
                                 @RequestParam(required = false) NotificationReadStatus status,
                                 @RequestParam(defaultValue = "0") int page,
                                 @RequestParam(defaultValue = "20") int size) {
        return service.list(userId(jwt), status, page, size);
    }

    @GetMapping("/recent")
    public List<NotificationResponse> recent(@AuthenticationPrincipal Jwt jwt) { return service.recent(userId(jwt)); }

    @GetMapping("/unread-count")
    public UnreadCountResponse unreadCount(@AuthenticationPrincipal Jwt jwt) { return new UnreadCountResponse(service.unreadCount(userId(jwt))); }

    @PatchMapping("/{id}/read")
    public NotificationResponse markRead(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) { return service.markRead(userId(jwt), id); }

    @PatchMapping("/read-all")
    public ResponseEntity<Void> markAllRead(@AuthenticationPrincipal Jwt jwt) {
        service.markAllRead(userId(jwt));
        return ResponseEntity.noContent().build();
    }

    private Long userId(Jwt jwt) {
        try { return Long.valueOf(jwt.getSubject()); }
        catch (RuntimeException ex) { throw new IllegalArgumentException("Authenticated user could not be resolved."); }
    }
}
