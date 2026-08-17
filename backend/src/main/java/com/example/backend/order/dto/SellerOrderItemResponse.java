package com.example.backend.order.dto;
import java.math.BigDecimal;
public record SellerOrderItemResponse(Long id,Long productId,String productName,Long variantId,String sku,int quantity,BigDecimal unitPrice,BigDecimal lineSubtotal){}
