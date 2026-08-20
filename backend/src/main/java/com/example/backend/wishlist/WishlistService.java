package com.example.backend.wishlist;

import com.example.backend.catalog.inventory.InventoryItem;
import com.example.backend.catalog.inventory.InventoryItemRepository;
import com.example.backend.catalog.inventory.ProductVariantRepository;
import com.example.backend.catalog.product.*;
import com.example.backend.common.exception.ResourceNotFoundException;
import com.example.backend.user.User;
import com.example.backend.user.UserRepository;
import com.example.backend.user.UserStatus;
import com.example.backend.wishlist.dto.WishlistDtos.WishlistItemResponse;
import com.example.backend.wishlist.dto.WishlistDtos.WishlistStatusResponse;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class WishlistService {
    private final WishlistItemRepository wishlist;
    private final UserRepository users;
    private final ProductRepository products;
    private final ProductImageRepository images;
    private final ProductVariantRepository variants;
    private final InventoryItemRepository inventory;

    public WishlistService(WishlistItemRepository wishlist, UserRepository users, ProductRepository products,
                           ProductImageRepository images, ProductVariantRepository variants, InventoryItemRepository inventory) {
        this.wishlist = wishlist;
        this.users = users;
        this.products = products;
        this.images = images;
        this.variants = variants;
        this.inventory = inventory;
    }

    @Transactional(readOnly = true)
    public List<WishlistItemResponse> list(Jwt jwt) {
        Long buyerId = currentBuyer(jwt).getId();
        return wishlist.findByBuyerIdOrderByCreatedAtDescIdDesc(buyerId).stream().map(this::response).toList();
    }

    @Transactional
    public WishlistItemResponse save(Jwt jwt, Long productId) {
        User buyer = currentBuyer(jwt);
        Product product = products.findById(productId).orElseThrow(() -> new ResourceNotFoundException("Product not found."));
        WishlistItem item = wishlist.findByBuyerIdAndProductId(buyer.getId(), productId).orElseGet(() -> {
            WishlistItem created = new WishlistItem();
            created.setBuyer(buyer);
            created.setProduct(product);
            return wishlist.save(created);
        });
        return response(item);
    }

    @Transactional
    public void remove(Jwt jwt, Long productId) {
        User buyer = currentBuyer(jwt);
        wishlist.deleteByBuyerIdAndProductId(buyer.getId(), productId);
    }

    @Transactional(readOnly = true)
    public WishlistStatusResponse status(Jwt jwt, Long productId) {
        User buyer = currentBuyer(jwt);
        return new WishlistStatusResponse(productId, wishlist.existsByBuyerIdAndProductId(buyer.getId(), productId));
    }

    private User currentBuyer(Jwt jwt) {
        Long userId = Long.valueOf(jwt.getSubject());
        User user = users.findById(userId).orElseThrow(() -> new ResourceNotFoundException("Buyer account not found."));
        if (user.getStatus() != UserStatus.ACTIVE) throw new IllegalStateException("Buyer account is not active.");
        return user;
    }

    private WishlistItemResponse response(WishlistItem item) {
        Product product = item.getProduct();
        int availableQuantity = variants.findByProductIdOrderByIdAsc(product.getId()).stream()
                .filter(v -> v.isActive())
                .map(v -> inventory.findByVariantId(v.getId()).orElse(null))
                .filter(java.util.Objects::nonNull)
                .mapToInt(InventoryItem::availableQuantity)
                .sum();
        boolean available = product.getStatus() == ProductStatus.ACTIVE && availableQuantity > 0;
        String message = product.getStatus() != ProductStatus.ACTIVE
                ? "This saved product is currently unavailable on NexaMarket."
                : availableQuantity < 1 ? "This saved product is currently out of stock." : null;
        String imageUrl = images.findByProductIdOrderByDisplayOrderAsc(product.getId()).stream()
                .findFirst().map(ProductImage::getImageUrl).orElse(null);
        return new WishlistItemResponse(item.getId(), product.getId(), product.getName(), product.getSlug(),
                product.getSeller().getBusinessName(), product.getCategory().getName(), product.getPrice(), imageUrl,
                availableQuantity, available, message, item.getCreatedAt());
    }
}
