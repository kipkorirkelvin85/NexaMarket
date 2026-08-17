package com.example.backend.referral.dto;

import java.time.Instant;

public record ReferralClickResponse(
        String attributionToken,
        Instant expiresAt,
        Long productId,
        String productSlug,
        String productName,
        String agentCode
) {}
