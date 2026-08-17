package com.example.backend.payment.dto;

import jakarta.validation.constraints.Size;

public record ManualConfirmPaymentRequest(
        @Size(max = 160) String providerReference
) {}
