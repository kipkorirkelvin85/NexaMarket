package com.example.backend.order.dto;
import com.example.backend.catalog.common.FulfillmentType;
import com.example.backend.order.OrderStatus;
import com.example.backend.order.SellerOrderStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
public record SellerOrderResponse(Long id,Long orderId,String orderNumber,OrderStatus orderStatus,SellerOrderStatus status,FulfillmentType fulfillmentType,String shippingZoneCode,String shippingZoneName,BigDecimal itemSubtotal,BigDecimal shippingAmount,BigDecimal totalAmount,String recipientName,String phoneNumber,String country,String city,String area,String addressLine1,String addressLine2,String deliveryInstructions,Instant paymentDueAt,List<SellerOrderItemResponse> items,Instant createdAt){}
