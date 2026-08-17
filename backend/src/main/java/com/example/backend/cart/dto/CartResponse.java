package com.example.backend.cart.dto;

import java.math.BigDecimal;
import java.util.List;

public record CartResponse(
        Long cartId,
        int itemCount,
        int distinctItems,
        BigDecimal subtotal,
        List<CartItemResponse> items
) {}
