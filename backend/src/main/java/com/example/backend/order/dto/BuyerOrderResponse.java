package com.example.backend.order.dto;
import com.example.backend.order.OrderStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
public record BuyerOrderResponse(Long id,String orderNumber,OrderStatus status,BigDecimal subtotal,BigDecimal shippingAmount,BigDecimal totalAmount,Instant paymentDueAt,String recipientName,String phoneNumber,String country,String city,String area,String addressLine1,String addressLine2,String deliveryInstructions,String agentCode,String referralCode,Long attributedProductId,List<SellerOrderSummaryResponse> sellerOrders,List<OrderItemResponse> items,Instant createdAt){}
