package com.example.backend.shipping.dto;
import com.example.backend.catalog.common.FulfillmentType;
import java.math.BigDecimal;
public record ShippingRateResponse(Long id,FulfillmentType fulfillmentType,BigDecimal baseFee,boolean active){}
