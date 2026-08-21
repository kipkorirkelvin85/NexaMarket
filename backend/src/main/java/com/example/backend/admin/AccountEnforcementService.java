package com.example.backend.admin;

import com.example.backend.common.exception.ResourceNotFoundException;
import com.example.backend.notification.NotificationService;
import com.example.backend.notification.NotificationSeverity;
import com.example.backend.notification.NotificationType;
import com.example.backend.user.User;
import com.example.backend.user.UserRepository;
import com.example.backend.user.UserStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountEnforcementService {

    private final UserRepository users;
    private final NotificationService notifications;

    public AccountEnforcementService(
            UserRepository users,
            NotificationService notifications
    ) {
        this.users = users;
        this.notifications = notifications;
    }

    @Transactional
    public User suspend(Long userId, String reason) {
        User user = requireUser(userId);
        String cleanReason = cleanReason(reason);

        if (user.getStatus() == UserStatus.SUSPENDED) {
            return user;
        }

        if (user.getStatus() == UserStatus.DISABLED) {
            throw new IllegalStateException(
                    "A disabled account cannot be suspended."
            );
        }

        if (user.getStatus() == UserStatus.PENDING_VERIFICATION) {
            throw new IllegalStateException(
                    "A pending-verification account cannot be suspended through account enforcement."
            );
        }

        user.setStatus(UserStatus.SUSPENDED);
        User saved = users.saveAndFlush(user);

        notifications.notifyUser(
                saved.getId(),
                NotificationType.ACCOUNT,
                NotificationSeverity.ERROR,
                "NexaMarket account suspended",
                "Your NexaMarket account has been suspended following an administrative review. "
                        + cleanReason,
                "USER",
                saved.getId().toString(),
                null,
                null,
                "account-enforcement:suspend:" + saved.getId() + ":" + System.currentTimeMillis()
        );

        return saved;
    }

    @Transactional
    public User restore(Long userId, String reason) {
        User user = requireUser(userId);
        String cleanReason = cleanReason(reason);

        if (user.getStatus() != UserStatus.SUSPENDED) {
            throw new IllegalStateException(
                    "Only a suspended account can be restored."
            );
        }

        user.setStatus(UserStatus.ACTIVE);
        User saved = users.saveAndFlush(user);

        notifications.notifyUser(
                saved.getId(),
                NotificationType.ACCOUNT,
                NotificationSeverity.SUCCESS,
                "NexaMarket account restored",
                "Your NexaMarket account has been restored following administrative review. "
                        + cleanReason,
                "USER",
                saved.getId().toString(),
                null,
                null,
                "account-enforcement:restore:" + saved.getId() + ":" + System.currentTimeMillis()
        );

        return saved;
    }


    @Transactional
    public User restrict(Long userId, String reason) {
        User user = requireUser(userId);
        String cleanReason = cleanReason(reason);

        if (user.getCommercialRestriction() == com.example.backend.user.CommercialRestriction.RESTRICTED) {
            return user;
        }

        user.setCommercialRestriction(
                com.example.backend.user.CommercialRestriction.RESTRICTED
        );
        user.setRestrictedAt(java.time.Instant.now());
        user.setRestrictionReason(cleanReason);

        User saved = users.saveAndFlush(user);

        notifications.notifyUser(
                saved.getId(),
                NotificationType.ACCOUNT,
                NotificationSeverity.WARNING,
                "NexaMarket account restricted",
                "Your NexaMarket account has been temporarily restricted from starting new commercial activity. "
                        + cleanReason,
                "USER",
                saved.getId().toString(),
                null,
                null,
                "account-enforcement:restrict:"
                        + saved.getId()
                        + ":"
                        + System.currentTimeMillis()
        );

        return saved;
    }

    @Transactional
    public User liftRestriction(Long userId, String reason) {
        User user = requireUser(userId);
        String cleanReason = cleanReason(reason);

        if (user.getCommercialRestriction()
                != com.example.backend.user.CommercialRestriction.RESTRICTED) {
            throw new IllegalStateException(
                    "Only a restricted account can have its restriction lifted."
            );
        }

        user.setCommercialRestriction(
                com.example.backend.user.CommercialRestriction.NONE
        );
        user.setRestrictedAt(null);
        user.setRestrictionReason(null);

        User saved = users.saveAndFlush(user);

        notifications.notifyUser(
                saved.getId(),
                NotificationType.ACCOUNT,
                NotificationSeverity.SUCCESS,
                "NexaMarket account restriction lifted",
                "Your NexaMarket commercial restriction has been lifted. "
                        + cleanReason,
                "USER",
                saved.getId().toString(),
                null,
                null,
                "account-enforcement:unrestrict:"
                        + saved.getId()
                        + ":"
                        + System.currentTimeMillis()
        );

        return saved;
    }

    private User requireUser(Long userId) {
        return users.findWithRolesById(userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User account not found.")
                );
    }

    private String cleanReason(String reason) {
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException(
                    "An account enforcement reason is required."
            );
        }

        String cleaned = reason.trim();

        if (cleaned.length() > 500) {
            throw new IllegalArgumentException(
                    "Account enforcement reason must not exceed 500 characters."
            );
        }

        return cleaned;
    }
}
