package com.example.backend.cart.dto;

import com.example.backend.catalog.common.FulfillmentType;

import java.math.BigDecimal;
import java.util.Map;

public record CartItemResponse(
        Long cartItemId,
        Long productId,
        String productName,
        String productSlug,
        String sellerName,
        String categoryName,
        String imageUrl,
        Long variantId,
        String sku,
        String variantName,
        Map<String, String> variantAttributes,
        int quantity,
        int availableQuantity,
        boolean stockSufficient,
        String availabilityMessage,
        BigDecimal unitPrice,
        BigDecimal lineSubtotal,
        FulfillmentType fulfillmentType
) {}
