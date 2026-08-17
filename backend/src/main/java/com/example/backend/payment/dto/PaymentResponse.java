package com.example.backend.payment.dto;

import com.example.backend.payment.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record PaymentResponse(
        Long id,
        Long orderId,
        String orderNumber,
        String paymentReference,
        PaymentMethod method,
        PaymentProvider provider,
        PaymentStatus status,
        BigDecimal amount,
        String currency,
        Instant paidAt,
        Instant createdAt,
        Instant updatedAt,
        List<PaymentAttemptResponse> attempts
) {}
