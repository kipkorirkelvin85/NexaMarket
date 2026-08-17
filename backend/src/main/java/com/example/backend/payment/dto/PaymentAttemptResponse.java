package com.example.backend.payment.dto;

import com.example.backend.payment.*;
import java.time.Instant;

public record PaymentAttemptResponse(
        Long id,
        int attemptNumber,
        String idempotencyKey,
        PaymentProvider provider,
        PaymentMethod method,
        PaymentAttemptStatus status,
        String providerReference,
        String merchantRequestId,
        String checkoutRequestId,
        String failureCode,
        String failureMessage,
        Instant initiatedAt,
        Instant completedAt
) {}
