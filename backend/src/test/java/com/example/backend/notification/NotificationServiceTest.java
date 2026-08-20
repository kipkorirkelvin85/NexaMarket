package com.example.backend.notification;

import com.example.backend.common.exception.ResourceNotFoundException;
import com.example.backend.notification.dto.NotificationDtos.NotificationPage;
import com.example.backend.user.User;
import com.example.backend.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {
    @Mock NotificationRepository notifications;
    @Mock UserRepository users;
    @InjectMocks NotificationService service;

    @Test
    void authenticatedUserListsOnlyOwnNotificationsNewestFirst() {
        Notification newer = row(2L, 7L, Instant.parse("2026-08-20T10:00:00Z"));
        Notification older = row(1L, 7L, Instant.parse("2026-08-19T10:00:00Z"));
        when(notifications.findByUserId(eq(7L), any(Pageable.class))).thenAnswer(invocation -> {
            Pageable pageable = invocation.getArgument(1);
            assertEquals("createdAt: DESC,id: DESC", pageable.getSort().toString());
            return new PageImpl<>(List.of(newer, older), pageable, 2);
        });

        NotificationPage page = service.list(7L, null, 0, 20);

        assertEquals(List.of(2L, 1L), page.content().stream().map(r -> r.id()).toList());
        verify(notifications).findByUserId(eq(7L), any(Pageable.class));
        verify(notifications, never()).findByUserId(eq(8L), any(Pageable.class));
    }

    @Test
    void cannotReadAnotherUsersNotification() {
        when(notifications.findByIdAndUserId(99L, 7L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.markRead(7L, 99L));
    }

    @Test
    void unreadCountUsesCountQuery() {
        when(notifications.countByUserIdAndReadAtIsNull(7L)).thenReturn(5L);
        assertEquals(5L, service.unreadCount(7L));
        verify(notifications).countByUserIdAndReadAtIsNull(7L);
        verify(notifications, never()).findAll();
    }

    @Test
    void markReadIsIdempotentAndScoped() {
        Notification notification = row(3L, 7L, Instant.now());
        when(notifications.findByIdAndUserId(3L, 7L)).thenReturn(Optional.of(notification));
        assertTrue(service.markRead(7L, 3L).read());
        Instant firstRead = notification.getReadAt();
        assertNotNull(firstRead);
        service.markRead(7L, 3L);
        assertEquals(firstRead, notification.getReadAt());
    }

    @Test
    void markAllReadUsesScopedBulkUpdate() {
        when(notifications.markAllRead(eq(7L), any(Instant.class))).thenReturn(4);
        assertEquals(4, service.markAllRead(7L));
        verify(notifications).markAllRead(eq(7L), any(Instant.class));
    }

    private Notification row(Long id, Long userId, Instant createdAt) {
        User user = new User(); user.setId(userId);
        Notification n = new Notification(); n.setId(id); n.setUser(user); n.setType(NotificationType.ORDER);
        n.setSeverity(NotificationSeverity.INFO); n.setTitle("Order update"); n.setMessage("Order changed."); n.setCreatedAt(createdAt);
        return n;
    }
}
