package com.example.backend.checkout.dto;
import com.example.backend.checkout.CheckoutStatus;
import com.example.backend.shipping.dto.CheckoutShipmentResponse;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
public record CheckoutSessionResponse(Long id,CheckoutStatus status,BigDecimal subtotal,BigDecimal shippingAmount,BigDecimal totalAmount,Instant expiresAt,Long addressId,String recipientName,String city,String country,String agentCode,Long attributedProductId,List<CheckoutItemResponse> items,List<CheckoutShipmentResponse> shipments){}
