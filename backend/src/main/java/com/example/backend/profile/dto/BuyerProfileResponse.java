package com.example.backend.profile.dto;

import java.time.Instant;

public record BuyerProfileResponse(
        Long id,
        Long userId,
        String preferredCity,
        boolean marketingOptIn,
        Instant createdAt,
        Instant updatedAt
) {
}
