package com.example.backend.checkout.dto;
import com.example.backend.catalog.common.FulfillmentType;
import java.math.BigDecimal;
public record CheckoutItemResponse(Long productId,String productName,Long variantId,String sku,String sellerName,FulfillmentType fulfillmentType,int quantity,BigDecimal unitPrice,BigDecimal lineSubtotal){}
