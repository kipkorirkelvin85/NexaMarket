package com.example.backend.checkout.dto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
public record CreateCheckoutRequest(Long addressId,@NotBlank @Size(max=120) String idempotencyKey,@Size(max=200) String attributionToken,@Size(max=32) String referralCode){}
