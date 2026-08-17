package com.example.backend.catalog.media;

import com.example.backend.agent.promotion.*;
import com.example.backend.catalog.product.ProductImage;
import com.example.backend.catalog.product.ProductImageRepository;
import com.example.backend.common.exception.ResourceNotFoundException;
import com.example.backend.profile.VerificationStatus;
import com.example.backend.profile.agent.AgentProfile;
import com.example.backend.profile.agent.AgentProfileRepository;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AgentProductMediaService {
    private final AgentProfileRepository agents;
    private final AgentPromotionRepository promotions;
    private final ProductImageRepository images;
    private final ProductMediaService mediaService;

    public AgentProductMediaService(AgentProfileRepository agents, AgentPromotionRepository promotions, ProductImageRepository images, ProductMediaService mediaService) {
        this.agents = agents;
        this.promotions = promotions;
        this.images = images;
        this.mediaService = mediaService;
    }

    @Transactional(readOnly = true)
    public ProductMediaService.StoredMedia download(Jwt jwt, Long productId, Long imageId) {
        Long userId = Long.valueOf(jwt.getSubject());
        AgentProfile agent = agents.findByUserId(userId).orElseThrow(() -> new ResourceNotFoundException("Agent profile not found."));
        if (agent.getVerificationStatus() != VerificationStatus.VERIFIED) throw new IllegalStateException("Agent must be verified to download product media.");
        AgentPromotion promotion = promotions.findByAgentIdAndProductId(agent.getId(), productId)
                .orElseThrow(() -> new ResourceNotFoundException("Active promotion not found."));
        if (promotion.getStatus() != AgentPromotionStatus.ACTIVE) throw new IllegalStateException("This promotion is not active.");
        ProductImage image = images.findById(imageId).orElseThrow(() -> new ResourceNotFoundException("Product image not found."));
        if (!image.getProduct().getId().equals(productId)) throw new ResourceNotFoundException("Product image not found.");
        return mediaService.load(imageId);
    }
}
