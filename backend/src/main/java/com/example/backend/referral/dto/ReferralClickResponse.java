package com.example.backend.referral.dto;

import com.example.backend.settings.ReferralAttributionModel;
import java.time.Instant;

public record ReferralClickResponse(
        String attributionToken,
        Instant expiresAt,
        Long productId,
        String productSlug,
        String productName,
        String agentCode,
        ReferralAttributionModel attributionModel
) {}
