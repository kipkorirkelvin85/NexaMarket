package com.example.backend.agent.marketplace.dto;

import com.example.backend.catalog.common.FulfillmentType;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public record AgentMarketProductResponse(
        Long id,
        String sellerName,
        String categoryName,
        String categorySlug,
        String name,
        String slug,
        String description,
        BigDecimal customerPrice,
        BigDecimal agentCommission,
        FulfillmentType fulfillmentType,
        List<String> imageUrls,
        Map<String, String> attributes,
        int availableStock,
        boolean savedForPromotion
) {}
