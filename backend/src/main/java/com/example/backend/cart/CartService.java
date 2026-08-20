package com.example.backend.cart;

import com.example.backend.cart.dto.*;
import com.example.backend.catalog.inventory.*;
import com.example.backend.catalog.product.*;
import com.example.backend.common.exception.ResourceNotFoundException;
import com.example.backend.user.User;
import com.example.backend.user.UserRepository;
import com.example.backend.user.UserStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class CartService {
    private final CartRepository carts;
    private final CartItemRepository items;
    private final ProductVariantRepository variants;
    private final ProductVariantAttributeRepository variantAttributes;
    private final InventoryItemRepository inventory;
    private final ProductImageRepository images;
    private final UserRepository users;

    public CartService(
            CartRepository carts,
            CartItemRepository items,
            ProductVariantRepository variants,
            ProductVariantAttributeRepository variantAttributes,
            InventoryItemRepository inventory,
            ProductImageRepository images,
            UserRepository users
    ) {
        this.carts = carts;
        this.items = items;
        this.variants = variants;
        this.variantAttributes = variantAttributes;
        this.inventory = inventory;
        this.images = images;
        this.users = users;
    }

    @Transactional
    public CartResponse current(Jwt jwt) {
        return response(currentOrCreateCart(jwt));
    }

    @Transactional
    public CartResponse add(Jwt jwt, AddCartItemRequest request) {
        Cart cart = currentOrCreateCart(jwt);
        ProductVariant variant = sellableVariant(request.variantId());
        InventoryItem inventoryItem = inventory.findByVariantId(variant.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Inventory not found for this variant."));

        CartItem cartItem = items.findByCartIdAndVariantId(cart.getId(), variant.getId()).orElse(null);
        int nextQuantity = request.quantity() + (cartItem == null ? 0 : cartItem.getQuantity());
        validateAvailable(inventoryItem, nextQuantity);

        if (cartItem == null) {
            cartItem = new CartItem();
            cartItem.setCart(cart);
            cartItem.setVariant(variant);
        }
        cartItem.setQuantity(nextQuantity);
        items.save(cartItem);
        return response(cart);
    }

    @Transactional
    public CartResponse update(Jwt jwt, Long itemId, UpdateCartItemRequest request) {
        Cart cart = currentOrCreateCart(jwt);
        CartItem cartItem = items.findByIdAndCartId(itemId, cart.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Cart item not found."));
        ProductVariant variant = sellableVariant(cartItem.getVariant().getId());
        InventoryItem inventoryItem = inventory.findByVariantId(variant.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Inventory not found for this variant."));
        validateAvailable(inventoryItem, request.quantity());
        cartItem.setQuantity(request.quantity());
        items.save(cartItem);
        return response(cart);
    }

    @Transactional
    public void remove(Jwt jwt, Long itemId) {
        Cart cart = currentOrCreateCart(jwt);
        CartItem cartItem = items.findByIdAndCartId(itemId, cart.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Cart item not found."));
        items.delete(cartItem);
    }

    @Transactional
    public void clear(Jwt jwt) {
        Cart cart = currentOrCreateCart(jwt);
        items.deleteByCartId(cart.getId());
    }

    private Cart currentOrCreateCart(Jwt jwt) {
        User buyer = currentBuyer(jwt);
        return carts.findByBuyerId(buyer.getId()).orElseGet(() -> {
            Cart cart = new Cart();
            cart.setBuyer(buyer);
            return carts.save(cart);
        });
    }

    private User currentBuyer(Jwt jwt) {
        Long userId = Long.valueOf(jwt.getSubject());
        User user = users.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Buyer account not found."));
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new IllegalStateException("Buyer account is not active.");
        }
        return user;
    }

    private ProductVariant sellableVariant(Long variantId) {
        ProductVariant variant = variants.findById(variantId)
                .orElseThrow(() -> new ResourceNotFoundException("Product variant not found."));
        Product product = variant.getProduct();
        if (!variant.isActive() || product.getStatus() != ProductStatus.ACTIVE) {
            throw new IllegalStateException("This product variant is not currently available for purchase.");
        }
        return variant;
    }

    private void validateAvailable(InventoryItem inventoryItem, int requestedQuantity) {
        if (inventoryItem.availableQuantity() < requestedQuantity) {
            throw new IllegalStateException(
                    "Only " + inventoryItem.availableQuantity() + " unit(s) are currently available."
            );
        }
    }

    private CartResponse response(Cart cart) {
        List<CartItemResponse> rows = items.findByCartIdOrderByIdAsc(cart.getId()).stream()
                .map(this::itemResponse)
                .toList();
        int itemCount = rows.stream().mapToInt(CartItemResponse::quantity).sum();
        BigDecimal subtotal = rows.stream()
                .map(CartItemResponse::lineSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new CartResponse(cart.getId(), itemCount, rows.size(), subtotal, rows);
    }

    private CartItemResponse itemResponse(CartItem cartItem) {
        ProductVariant variant = cartItem.getVariant();
        Product product = variant.getProduct();
        InventoryItem inventoryItem = inventory.findByVariantId(variant.getId())
                .orElseThrow(() -> new IllegalStateException("Inventory record is missing for cart variant."));

        BigDecimal unitPrice = variant.getPriceOverride() == null ? product.getPrice() : variant.getPriceOverride();
        BigDecimal lineSubtotal = unitPrice.multiply(BigDecimal.valueOf(cartItem.getQuantity()));
        Map<String, String> attributes = new LinkedHashMap<>();
        for (ProductVariantAttribute attribute : variantAttributes.findByVariantId(variant.getId())) {
            attributes.put(attribute.getKey(), attribute.getValue());
        }
        String imageUrl = images.findByProductIdOrderByDisplayOrderAsc(product.getId()).stream()
                .findFirst()
                .map(ProductImage::getImageUrl)
                .orElse(null);

        return new CartItemResponse(
                cartItem.getId(),
                product.getId(),
                product.getName(),
                product.getSlug(),
                product.getSeller().getBusinessName(),
                product.getCategory().getName(),
                imageUrl,
                variant.getId(),
                variant.getSku(),
                variant.getName(),
                attributes,
                cartItem.getQuantity(),
                inventoryItem.availableQuantity(),
                product.getStatus() == ProductStatus.ACTIVE && variant.isActive() && inventoryItem.availableQuantity() >= cartItem.getQuantity(),
                product.getStatus() != ProductStatus.ACTIVE ? "This product is no longer available on NexaMarket." : !variant.isActive() ? "This product option is no longer available." : inventoryItem.availableQuantity() < cartItem.getQuantity() ? "Stock changed. Reduce this quantity before checkout." : null,
                unitPrice,
                lineSubtotal,
                product.getFulfillmentType()
        );
    }
}
