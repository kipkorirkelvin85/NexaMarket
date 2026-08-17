package com.example.backend.agent.marketplace.dto;

import java.math.BigDecimal;

public record AgentPromotionSummaryResponse(
        long eligibleProducts,
        long savedProducts,
        BigDecimal highestCommission
) {}
