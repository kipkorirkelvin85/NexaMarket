package com.example.backend.admin.dto;

import com.example.backend.profile.VerificationStatus;
import jakarta.validation.constraints.NotNull;

public record VerificationDecisionRequest(
        @NotNull VerificationStatus verificationStatus
) {
}
