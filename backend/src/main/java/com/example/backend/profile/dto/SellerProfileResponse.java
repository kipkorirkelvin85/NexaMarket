package com.example.backend.profile.dto;

import com.example.backend.profile.ProfileStatus;
import com.example.backend.profile.VerificationStatus;

import java.time.Instant;

public record SellerProfileResponse(
        Long id,
        Long userId,
        String businessName,
        String businessDescription,
        String businessPhone,
        String country,
        String city,
        String addressLine,
        VerificationStatus verificationStatus,
        ProfileStatus status,
        Instant createdAt,
        Instant updatedAt
) {
}
