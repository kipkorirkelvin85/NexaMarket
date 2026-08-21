package com.example.backend.referral;

import com.example.backend.agent.promotion.AgentPromotionStatus;
import com.example.backend.agent.referral.ReferralLink;
import com.example.backend.agent.referral.ReferralLinkRepository;
import com.example.backend.agent.referral.ReferralLinkStatus;
import com.example.backend.catalog.product.Product;
import com.example.backend.catalog.product.ProductStatus;
import com.example.backend.common.exception.ResourceNotFoundException;
import com.example.backend.profile.ProfileStatus;
import com.example.backend.profile.VerificationStatus;
import com.example.backend.profile.agent.AgentProfile;
import com.example.backend.referral.dto.ReferralClickResponse;
import com.example.backend.settings.MarketplaceSettingsService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;

@Service
@Transactional
public class PublicReferralService {
    private final ReferralLinkRepository links;
    private final ReferralClickRepository clicks;
    private final SecureRandom random = new SecureRandom();
    private final MarketplaceSettingsService marketplaceSettings;

    public PublicReferralService(
            ReferralLinkRepository links,
            ReferralClickRepository clicks,
            MarketplaceSettingsService marketplaceSettings
    ) {
        this.links = links;
        this.clicks = clicks;
        this.marketplaceSettings = marketplaceSettings;
    }

    public ReferralClickResponse registerClick(String referralCode) {
        ReferralLink link = links.findByReferralCodeAndStatus(referralCode.trim().toUpperCase(), ReferralLinkStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("Referral link was not found or is no longer active."));

        if (link.getPromotion().getStatus() != AgentPromotionStatus.ACTIVE) {
            throw new ResourceNotFoundException("Referral promotion is no longer active.");
        }
        AgentProfile agent = link.getPromotion().getAgent();
        if (agent.getVerificationStatus() != VerificationStatus.VERIFIED || agent.getStatus() != ProfileStatus.ACTIVE) {
            throw new ResourceNotFoundException("Referral agent is not currently active.");
        }
        Product product = link.getPromotion().getProduct();
        if (product.getStatus() != ProductStatus.ACTIVE) {
            throw new ResourceNotFoundException("Referral product is not currently available.");
        }

        String rawToken = newAttributionToken();
        int attributionDays = marketplaceSettings.referralAttributionDays();
        Instant expiresAt = Instant.now().plus(attributionDays, ChronoUnit.DAYS);
        ReferralClick click = new ReferralClick();
        click.setReferralLink(link);
        click.setAttributionTokenHash(sha256(rawToken));
        click.setExpiresAt(expiresAt);
        clicks.saveAndFlush(click);

        return new ReferralClickResponse(
                rawToken,
                expiresAt,
                product.getId(),
                product.getSlug(),
                product.getName(),
                agent.getAgentCode(),
                marketplaceSettings.referralAttributionModel()
        );
    }

    private String newAttributionToken() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is unavailable.", ex);
        }
    }
}
