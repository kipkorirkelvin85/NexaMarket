package com.example.backend.payment.dto;

import com.example.backend.payment.PaymentMethod;
import jakarta.validation.constraints.*;

public record CreatePaymentRequest(
        @NotNull PaymentMethod method,
        @NotBlank @Size(max = 120) String idempotencyKey,
        @Size(max = 20) String phoneNumber
) {}
