package com.example.backend.payment.daraja.dto;

public record DarajaStkQueryRequest(
        String BusinessShortCode,
        String Password,
        String Timestamp,
        String CheckoutRequestID
) {}
