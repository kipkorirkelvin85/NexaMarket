package com.example.backend.profile.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AgentOnboardingRequest(
        @NotBlank @Size(max = 120) String displayName,
        @NotBlank @Size(max = 32) String phoneNumber,
        @NotBlank @Size(max = 120) String city
) {
}
