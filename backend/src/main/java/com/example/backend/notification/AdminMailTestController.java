package com.example.backend.notification;

import com.example.backend.common.exception.ResourceNotFoundException;
import com.example.backend.user.User;
import com.example.backend.user.UserRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/mail")
@PreAuthorize("hasRole('ADMIN')")
@ConditionalOnProperty(name = "app.mail.test-endpoint-enabled", havingValue = "true")
public class AdminMailTestController {

    private final NotificationService notifications;
    private final UserRepository users;

    public AdminMailTestController(NotificationService notifications, UserRepository users) {
        this.notifications = notifications;
        this.users = users;
    }

    @PostMapping("/test/{userId}")
    public Map<String, Object> sendTest(@PathVariable Long userId) {
        User user = users.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Test email recipient not found."));

        String runId = UUID.randomUUID().toString();
        notifications.notifyUser(
                userId,
                NotificationType.SYSTEM,
                NotificationSeverity.INFO,
                "Email delivery test",
                "This is a NexaMarket outbound email delivery test. If you received this message, SMTP delivery is working.",
                "EMAIL_TEST",
                runId,
                "/notifications",
                null,
                "mail-test:" + runId
        );

        return Map.of(
                "queued", true,
                "userId", userId,
                "email", user.getEmail(),
                "runId", runId
        );
    }
}
