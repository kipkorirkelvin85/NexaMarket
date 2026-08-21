package com.example.backend.agent.orders;

import java.math.BigDecimal;
import java.time.Instant;

public record AgentGeneratedOrderResponse(
        Long commissionId,
        Long orderId,
        String orderNumber,
        Long sellerOrderId,
        String sellerName,
        String referralCode,
        String orderStatus,
        String sellerOrderStatus,
        BigDecimal orderTotal,
        BigDecimal commissionAmount,
        String commissionCurrency,
        String commissionStatus,
        Instant confirmedAt,
        Instant availableAt,
        Instant paidAt,
        Instant createdAt
) {}
