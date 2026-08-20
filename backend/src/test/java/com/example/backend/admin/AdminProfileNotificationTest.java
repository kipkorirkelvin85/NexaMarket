package com.example.backend.admin;

import com.example.backend.admin.dto.VerificationDecisionRequest;
import com.example.backend.notification.NotificationService;
import com.example.backend.notification.NotificationSeverity;
import com.example.backend.notification.NotificationType;
import com.example.backend.profile.VerificationStatus;
import com.example.backend.profile.agent.AgentProfileRepository;
import com.example.backend.profile.seller.SellerProfile;
import com.example.backend.profile.seller.SellerProfileRepository;
import com.example.backend.user.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminProfileNotificationTest {
    @Mock SellerProfileRepository sellers;
    @Mock AgentProfileRepository agents;
    @Mock NotificationService notifications;

    @Test
    void successfulVerificationTransitionCreatesUserNotification() {
        User user = new User(); user.setId(42L);
        SellerProfile seller = new SellerProfile(); seller.setId(9L); seller.setUser(user);
        seller.setBusinessName("Nexa Seller"); seller.setVerificationStatus(VerificationStatus.PENDING);
        when(sellers.findById(9L)).thenReturn(Optional.of(seller));
        when(sellers.saveAndFlush(seller)).thenReturn(seller);
        AdminProfileService service = new AdminProfileService(sellers, agents, notifications);

        service.decideSellerVerification(9L, new VerificationDecisionRequest(VerificationStatus.VERIFIED));

        verify(notifications).notifyUser(eq(42L), eq(NotificationType.ACCOUNT), eq(NotificationSeverity.SUCCESS),
                eq("Seller account verified"), anyString(), eq("SELLER_PROFILE"), eq("9"), eq("/seller/dashboard"),
                isNull(), eq("seller-verification:9:VERIFIED"));
    }

    @Test
    void repeatedVerificationDecisionDoesNotDuplicateNotification() {
        User user = new User(); user.setId(42L);
        SellerProfile seller = new SellerProfile(); seller.setId(9L); seller.setUser(user);
        seller.setBusinessName("Nexa Seller"); seller.setVerificationStatus(VerificationStatus.VERIFIED);
        when(sellers.findById(9L)).thenReturn(Optional.of(seller));
        AdminProfileService service = new AdminProfileService(sellers, agents, notifications);

        service.decideSellerVerification(9L, new VerificationDecisionRequest(VerificationStatus.VERIFIED));

        verifyNoInteractions(notifications);
        verify(sellers, never()).saveAndFlush(any());
    }
}
