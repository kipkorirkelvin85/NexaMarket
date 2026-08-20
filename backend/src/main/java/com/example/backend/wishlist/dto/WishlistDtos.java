package com.example.backend.wishlist.dto;

import java.math.BigDecimal;
import java.time.Instant;

public final class WishlistDtos {
    private WishlistDtos() {}

    public record WishlistItemResponse(
            Long id,
            Long productId,
            String name,
            String slug,
            String sellerName,
            String categoryName,
            BigDecimal price,
            String imageUrl,
            int availableQuantity,
            boolean available,
            String availabilityMessage,
            Instant savedAt
    ) {}

    public record WishlistStatusResponse(Long productId, boolean wishlisted) {}
}
