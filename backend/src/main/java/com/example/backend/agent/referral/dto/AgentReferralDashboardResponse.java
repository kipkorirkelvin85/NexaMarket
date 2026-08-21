package com.example.backend.agent.referral.dto;

import java.time.Instant;
import java.util.List;

public record AgentReferralDashboardResponse(
        long activeLinks,
        long totalClicks,
        List<ReferralRow> referrals
) {
    public record ReferralRow(
            Long productId,
            String productName,
            String productSlug,
            String referralCode,
            String referralUrl,
            String status,
            long clicks,
            Instant createdAt
    ) {
    }
}
