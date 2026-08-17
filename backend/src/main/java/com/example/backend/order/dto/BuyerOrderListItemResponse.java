package com.example.backend.order.dto;
import com.example.backend.order.OrderStatus;
import java.math.BigDecimal;
import java.time.Instant;
public record BuyerOrderListItemResponse(Long id,String orderNumber,OrderStatus status,BigDecimal totalAmount,int itemCount,Instant paymentDueAt,Instant createdAt){}
