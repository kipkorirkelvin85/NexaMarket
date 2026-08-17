package com.example.backend.payment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ManualFailPaymentRequest(
        @NotBlank @Size(max = 80) String failureCode,
        @NotBlank @Size(max = 500) String failureMessage
) {}
