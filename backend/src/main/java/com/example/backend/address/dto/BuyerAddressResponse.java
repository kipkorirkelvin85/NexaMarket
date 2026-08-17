package com.example.backend.address.dto;

public record BuyerAddressResponse(
        Long id, String label, String recipientName, String phoneNumber,
        String country, String city, String area, String addressLine1,
        String addressLine2, String deliveryInstructions, boolean defaultAddress
) {}
