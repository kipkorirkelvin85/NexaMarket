package com.example.backend.profile.dto;

import com.example.backend.profile.ProfileStatus;
import com.example.backend.profile.VerificationStatus;

import java.time.Instant;

public record AgentProfileResponse(
        Long id,
        Long userId,
        String agentCode,
        String displayName,
        String phoneNumber,
        String city,
        VerificationStatus verificationStatus,
        ProfileStatus status,
        Instant createdAt,
        Instant updatedAt
) {
}
