package com.example.backend.agent.marketplace;

import com.example.backend.agent.marketplace.dto.AgentMarketProductResponse;
import com.example.backend.agent.marketplace.dto.AgentPromotionSummaryResponse;
import com.example.backend.agent.promotion.AgentPromotion;
import com.example.backend.agent.promotion.AgentPromotionRepository;
import com.example.backend.agent.promotion.AgentPromotionStatus;
import com.example.backend.catalog.inventory.InventoryItem;
import com.example.backend.catalog.inventory.InventoryItemRepository;
import com.example.backend.catalog.inventory.ProductVariant;
import com.example.backend.catalog.inventory.ProductVariantRepository;
import com.example.backend.catalog.product.*;
import com.example.backend.common.exception.ResourceNotFoundException;
import com.example.backend.user.CommercialRestrictionService;
import com.example.backend.profile.ProfileStatus;
import com.example.backend.profile.VerificationStatus;
import com.example.backend.profile.agent.AgentProfile;
import com.example.backend.profile.agent.AgentProfileRepository;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;

@Service
@Transactional
public class AgentMarketplaceService {
    private final AgentProfileRepository agents;
    private final ProductRepository products;
    private final ProductImageRepository images;
    private final ProductAttributeValueRepository productAttributes;
    private final ProductVariantRepository variants;
    private final InventoryItemRepository inventory;
    private final AgentPromotionRepository promotions;
    private final CommercialRestrictionService commercialRestrictions;

    public AgentMarketplaceService(
            AgentProfileRepository agents,
            ProductRepository products,
            ProductImageRepository images,
            ProductAttributeValueRepository productAttributes,
            ProductVariantRepository variants,
            InventoryItemRepository inventory,
            AgentPromotionRepository promotions,
            CommercialRestrictionService commercialRestrictions
    ) {
        this.agents = agents;
        this.products = products;
        this.images = images;
        this.productAttributes = productAttributes;
        this.variants = variants;
        this.inventory = inventory;
        this.promotions = promotions;
        this.commercialRestrictions = commercialRestrictions;
    }

    @Transactional(readOnly = true)
    public List<AgentMarketProductResponse> list(Jwt jwt, String category) {
        AgentProfile agent = verifiedAgent(jwt);
        List<Product> candidates = (category == null || category.isBlank())
                ? products.findByStatusOrderByCreatedAtDesc(ProductStatus.ACTIVE)
                : products.findByStatusAndCategorySlugOrderByCreatedAtDesc(ProductStatus.ACTIVE, category.trim());
        return candidates.stream()
                .filter(this::isPromotionEligible)
                .map(product -> response(agent, product))
                .toList();
    }

    @Transactional(readOnly = true)
    public AgentMarketProductResponse one(Jwt jwt, String slug) {
        AgentProfile agent = verifiedAgent(jwt);
        Product product = products.findBySlugAndStatus(slug, ProductStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found."));
        if (!isPromotionEligible(product)) {
            throw new ResourceNotFoundException("Product is not currently available for agent promotion.");
        }
        return response(agent, product);
    }

    @Transactional(readOnly = true)
    public List<AgentMarketProductResponse> saved(Jwt jwt) {
        AgentProfile agent = verifiedAgent(jwt);
        return promotions.findAllByAgentIdAndStatusOrderByUpdatedAtDesc(agent.getId(), AgentPromotionStatus.ACTIVE)
                .stream()
                .map(AgentPromotion::getProduct)
                .filter(this::isPromotionEligible)
                .map(product -> response(agent, product))
                .toList();
    }

    public AgentMarketProductResponse save(Jwt jwt, Long productId) {
        commercialRestrictions.requireCommercialActivityAllowed(jwt);
        AgentProfile agent = verifiedAgent(jwt);
        Product product = products.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found."));
        if (!isPromotionEligible(product)) {
            throw new IllegalArgumentException("Product is not currently eligible for agent promotion.");
        }
        AgentPromotion promotion = promotions.findByAgentIdAndProductId(agent.getId(), productId).orElseGet(AgentPromotion::new);
        if (promotion.getId() == null) {
            promotion.setAgent(agent);
            promotion.setProduct(product);
        }
        promotion.setStatus(AgentPromotionStatus.ACTIVE);
        promotions.saveAndFlush(promotion);
        return response(agent, product);
    }

    public void remove(Jwt jwt, Long productId) {
        AgentProfile agent = verifiedAgent(jwt);
        AgentPromotion promotion = promotions.findByAgentIdAndProductId(agent.getId(), productId)
                .orElseThrow(() -> new ResourceNotFoundException("Saved promotion was not found."));
        promotion.setStatus(AgentPromotionStatus.REMOVED);
        promotions.saveAndFlush(promotion);
    }

    @Transactional(readOnly = true)
    public AgentPromotionSummaryResponse summary(Jwt jwt) {
        AgentProfile agent = verifiedAgent(jwt);
        List<Product> eligible = products.findByStatusOrderByCreatedAtDesc(ProductStatus.ACTIVE).stream()
                .filter(this::isPromotionEligible)
                .toList();
        long savedCount = promotions.findAllByAgentIdAndStatusOrderByUpdatedAtDesc(agent.getId(), AgentPromotionStatus.ACTIVE)
                .stream().map(AgentPromotion::getProduct).filter(this::isPromotionEligible).count();
        BigDecimal highest = eligible.stream().map(Product::getAgentCommission).max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
        return new AgentPromotionSummaryResponse(eligible.size(), savedCount, highest);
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
            throw new IllegalStateException("Agent must be verified before accessing the promotion marketplace.");
        }
        if (agent.getStatus() != ProfileStatus.ACTIVE) {
            throw new IllegalStateException("Agent account is not active.");
        }
        return agent;
    }

    private boolean isPromotionEligible(Product product) {
        if (product.getStatus() != ProductStatus.ACTIVE) return false;
        if (product.getAgentCommission() == null || product.getAgentCommission().compareTo(BigDecimal.ZERO) <= 0) return false;
        return availableStock(product.getId()) > 0;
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

    private AgentMarketProductResponse response(AgentProfile agent, Product product) {
        List<String> imageUrls = images.findByProductIdOrderByDisplayOrderAsc(product.getId()).stream()
                .map(ProductImage::getImageUrl)
                .toList();
        Map<String, String> attributes = new LinkedHashMap<>();
        for (ProductAttributeValue value : productAttributes.findByProductId(product.getId())) {
            attributes.put(value.getDefinition().getKey(), value.getValue());
        }
        boolean saved = promotions.existsByAgentIdAndProductIdAndStatus(agent.getId(), product.getId(), AgentPromotionStatus.ACTIVE);
        return new AgentMarketProductResponse(
                product.getId(),
                product.getSeller().getBusinessName(),
                product.getCategory().getName(),
                product.getCategory().getSlug(),
                product.getName(),
                product.getSlug(),
                product.getDescription(),
                product.getPrice(),
                product.getAgentCommission(),
                product.getFulfillmentType(),
                imageUrls,
                attributes,
                availableStock(product.getId()),
                saved
        );
    }
}
