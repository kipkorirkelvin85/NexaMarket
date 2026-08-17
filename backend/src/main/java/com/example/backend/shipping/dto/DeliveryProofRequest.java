package com.example.backend.shipping.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DeliveryProofRequest(
        @NotBlank @Size(max = 40) String proofType,
        @Size(max = 500) String referenceUrl,
        @Size(max = 160) String recipientName,
        @Size(max = 500) String notes
) {}
