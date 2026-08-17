package com.example.backend.address.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record BuyerAddressRequest(
        @NotBlank @Size(max = 80) String label,
        @NotBlank @Size(max = 160) String recipientName,
        @NotBlank @Size(max = 32) String phoneNumber,
        @NotBlank @Size(max = 100) String country,
        @NotBlank @Size(max = 120) String city,
        @Size(max = 160) String area,
        @NotBlank @Size(max = 255) String addressLine1,
        @Size(max = 255) String addressLine2,
        @Size(max = 500) String deliveryInstructions,
        boolean defaultAddress
) {}
