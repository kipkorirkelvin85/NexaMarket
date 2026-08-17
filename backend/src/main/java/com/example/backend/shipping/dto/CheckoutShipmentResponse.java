package com.example.backend.shipping.dto;
import com.example.backend.catalog.common.FulfillmentType;
import java.math.BigDecimal;
public record CheckoutShipmentResponse(Long id,Long sellerId,String sellerName,FulfillmentType fulfillmentType,Long shippingZoneId,String shippingZoneName,BigDecimal shippingAmount,int itemCount){}
