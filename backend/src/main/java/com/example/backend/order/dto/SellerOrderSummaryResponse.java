package com.example.backend.order.dto;
import com.example.backend.catalog.common.FulfillmentType;
import com.example.backend.order.SellerOrderStatus;
import java.math.BigDecimal;
public record SellerOrderSummaryResponse(Long id,Long sellerId,String sellerName,FulfillmentType fulfillmentType,String shippingZoneCode,String shippingZoneName,BigDecimal itemSubtotal,BigDecimal shippingAmount,BigDecimal totalAmount,SellerOrderStatus status){}
