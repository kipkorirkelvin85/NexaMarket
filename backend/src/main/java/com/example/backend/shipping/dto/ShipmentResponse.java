package com.example.backend.shipping.dto;
import com.example.backend.catalog.common.FulfillmentType;
import com.example.backend.shipping.ShipmentStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
public record ShipmentResponse(Long id,Long sellerOrderId,Long orderId,String orderNumber,String sellerName,ShipmentStatus status,FulfillmentType fulfillmentType,String shippingZoneCode,String shippingZoneName,BigDecimal shippingAmount,List<ShipmentEventResponse> events,DeliveryProofResponse deliveryProof,Instant createdAt,Instant updatedAt){}
