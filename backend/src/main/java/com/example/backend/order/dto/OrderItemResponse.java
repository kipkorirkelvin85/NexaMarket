package com.example.backend.order.dto;
import com.example.backend.catalog.common.FulfillmentType;
import java.math.BigDecimal;
public record OrderItemResponse(Long id,Long productId,String productName,Long variantId,String sku,String sellerName,FulfillmentType fulfillmentType,int quantity,BigDecimal unitPrice,BigDecimal lineSubtotal,BigDecimal agentCommissionSnapshot,boolean attributed){}
