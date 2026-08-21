package com.example.backend.agent.referral;

import com.example.backend.agent.promotion.AgentPromotion;
import com.example.backend.agent.promotion.AgentPromotionRepository;
import com.example.backend.agent.promotion.AgentPromotionStatus;
import com.example.backend.agent.referral.dto.AgentShareKitResponse;
import com.example.backend.agent.referral.dto.AgentReferralDashboardResponse;
import com.example.backend.catalog.inventory.InventoryItem;
import com.example.backend.catalog.inventory.InventoryItemRepository;
import com.example.backend.catalog.inventory.ProductVariant;
import com.example.backend.catalog.inventory.ProductVariantRepository;
import com.example.backend.catalog.product.Product;
import com.example.backend.catalog.product.ProductImageRepository;
import com.example.backend.catalog.product.ProductStatus;
import com.example.backend.common.exception.ResourceNotFoundException;
import com.example.backend.profile.ProfileStatus;
import com.example.backend.profile.VerificationStatus;
import com.example.backend.profile.agent.AgentProfile;
import com.example.backend.profile.agent.AgentProfileRepository;
import com.example.backend.referral.ReferralClickRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;

@Service
@Transactional
public class AgentReferralService {
    private static final char[] CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789".toCharArray();

    private final AgentProfileRepository agents;
    private final AgentPromotionRepository promotions;
    private final ReferralLinkRepository links;
    private final ReferralClickRepository clicks;
    private final ProductImageRepository images;
    private final ProductVariantRepository variants;
    private final InventoryItemRepository inventory;
    private final SecureRandom random = new SecureRandom();
    private final String frontendBaseUrl;

    public AgentReferralService(
            AgentProfileRepository agents,
            AgentPromotionRepository promotions,
            ReferralLinkRepository links,
            ReferralClickRepository clicks,
            ProductImageRepository images,
            ProductVariantRepository variants,
            InventoryItemRepository inventory,
            @Value("${app.frontend-base-url:http://localhost:3000}") String frontendBaseUrl
    ) {
        this.agents = agents;
        this.promotions = promotions;
        this.links = links;
        this.clicks = clicks;
        this.images = images;
        this.variants = variants;
        this.inventory = inventory;
        this.frontendBaseUrl = frontendBaseUrl.replaceAll("/+$", "");
    }

    public AgentShareKitResponse shareKit(Jwt jwt, Long productId) {
        AgentProfile agent = verifiedAgent(jwt);
        AgentPromotion promotion = promotions.findByAgentIdAndProductId(agent.getId(), productId)
                .orElseThrow(() -> new ResourceNotFoundException("Save this product to My Promotions before creating a share kit."));
        if (promotion.getStatus() != AgentPromotionStatus.ACTIVE) {
            throw new IllegalStateException("This promotion is not active.");
        }
        Product product = promotion.getProduct();
        ensureEligible(product);

        ReferralLink link = links.findByPromotionId(promotion.getId()).orElseGet(() -> createLink(promotion));
        if (link.getStatus() != ReferralLinkStatus.ACTIVE) {
            throw new IllegalStateException("This referral link is disabled.");
        }

        var productImages = images.findByProductIdOrderByDisplayOrderAsc(product.getId());
        String imageUrl = productImages.stream().findFirst().map(image -> image.getImageUrl()).orElse(null);
        var media = productImages.stream().map(image -> new com.example.backend.agent.referral.dto.AgentShareMediaResponse(
                image.getId(),
                image.getImageUrl(),
                image.getOriginalFilename(),
                image.isPrimaryImage(),
                image.isUploadedMedia()
        )).toList();
        long trackedClicks = clicks.countByReferralLinkId(link.getId());
        return new AgentShareKitResponse(
                product.getId(),
                product.getName(),
                product.getSlug(),
                imageUrl,
                product.getPrice(),
                product.getAgentCommission(),
                agent.getAgentCode(),
                link.getReferralCode(),
                frontendBaseUrl + "/r/" + link.getReferralCode(),
                trackedClicks,
                media
        );
    }


    @Transactional
    public AgentReferralDashboardResponse dashboard(Jwt jwt) {
        AgentProfile agent = verifiedAgent(jwt);

        var activePromotions = promotions.findAllByAgentIdAndStatusOrderByUpdatedAtDesc(
                agent.getId(),
                AgentPromotionStatus.ACTIVE
        );

        var rows = activePromotions.stream()
                .map(promotion -> {
                    ReferralLink link = links.findByPromotionId(promotion.getId())
                            .orElseGet(() -> createLink(promotion));

                    long clickCount = clicks.countByReferralLinkId(link.getId());

                    return new AgentReferralDashboardResponse.ReferralRow(
                            promotion.getProduct().getId(),
                            promotion.getProduct().getName(),
                            promotion.getProduct().getSlug(),
                            link.getReferralCode(),
                            frontendBaseUrl + "/r/" + link.getReferralCode(),
                            link.getStatus().name(),
                            clickCount,
                            link.getCreatedAt()
                    );
                })
                .toList();

        long totalClicks = rows.stream()
                .mapToLong(AgentReferralDashboardResponse.ReferralRow::clicks)
                .sum();

        long activeLinks = rows.stream()
                .filter(row -> "ACTIVE".equals(row.status()))
                .count();

        return new AgentReferralDashboardResponse(
                activeLinks,
                totalClicks,
                rows
        );
    }

    private ReferralLink createLink(AgentPromotion promotion) {
        ReferralLink link = new ReferralLink();
        link.setPromotion(promotion);
        link.setReferralCode(generateUniqueCode());
        link.setStatus(ReferralLinkStatus.ACTIVE);
        return links.saveAndFlush(link);
    }

    private String generateUniqueCode() {
        for (int attempt = 0; attempt < 20; attempt++) {
            StringBuilder builder = new StringBuilder("NX-");
            for (int i = 0; i < 10; i++) builder.append(CODE_CHARS[random.nextInt(CODE_CHARS.length)]);
            String code = builder.toString();
            if (!links.existsByReferralCode(code)) return code;
        }
        throw new IllegalStateException("Unable to generate a unique referral code.");
    }

    private AgentProfile verifiedAgent(Jwt jwt) {
        Long userId;
        try {
            userId = Long.valueOf(jwt.getSubject());
        } catch (NumberFormatException ex) {
            throw new ResourceNotFoundException("Authenticated user could not be resolved.");
        }
        AgentProfile agent = agents.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Agent profile has not been created yet."));
        if (agent.getVerificationStatus() != VerificationStatus.VERIFIED) {
            throw new IllegalStateException("Agent must be verified before creating referral links.");
        }
        if (agent.getStatus() != ProfileStatus.ACTIVE) {
            throw new IllegalStateException("Agent account is not active.");
        }
        return agent;
    }

    private void ensureEligible(Product product) {
        if (product.getStatus() != ProductStatus.ACTIVE) {
            throw new IllegalStateException("Product is not currently active.");
        }
        if (product.getAgentCommission() == null || product.getAgentCommission().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalStateException("Product does not currently offer an agent commission.");
        }
        if (availableStock(product.getId()) <= 0) {
            throw new IllegalStateException("Product is currently out of stock.");
        }
    }

    private int availableStock(Long productId) {
        int total = 0;
        for (ProductVariant variant : variants.findByProductIdOrderByIdAsc(productId)) {
            if (!variant.isActive()) continue;
            InventoryItem item = inventory.findByVariantId(variant.getId()).orElse(null);
            if (item != null) total += Math.max(0, item.availableQuantity());
        }
        return total;
    }
}
