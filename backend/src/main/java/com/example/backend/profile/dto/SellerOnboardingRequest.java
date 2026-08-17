package com.example.backend.profile.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SellerOnboardingRequest(
        @NotBlank @Size(max = 180) String businessName,
        @Size(max = 1200) String businessDescription,
        @NotBlank @Size(max = 32) String businessPhone,
        @NotBlank @Size(max = 100) String country,
        @NotBlank @Size(max = 120) String city,
        @Size(max = 255) String addressLine
) {
}
