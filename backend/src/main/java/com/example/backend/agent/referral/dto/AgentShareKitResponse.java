package com.example.backend.agent.referral.dto;

import java.math.BigDecimal;
import java.util.List;

public record AgentShareKitResponse(
        Long productId,
        String productName,
        String productSlug,
        String imageUrl,
        BigDecimal customerPrice,
        BigDecimal agentCommission,
        String agentCode,
        String referralCode,
        String referralUrl,
        long trackedClicks,
        List<AgentShareMediaResponse> media
) {}
