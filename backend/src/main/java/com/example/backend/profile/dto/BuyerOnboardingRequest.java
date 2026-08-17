package com.example.backend.profile.dto;

import jakarta.validation.constraints.Size;

public record BuyerOnboardingRequest(
        @Size(max = 120) String preferredCity,
        boolean marketingOptIn
) {
}
