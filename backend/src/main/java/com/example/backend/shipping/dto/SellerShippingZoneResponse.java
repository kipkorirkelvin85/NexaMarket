package com.example.backend.shipping.dto;

import java.util.List;

public record SellerShippingZoneResponse(Long id, String code, String name, String country, String city, int priority, boolean active, List<SellerShippingRateResponse> rates) {}
