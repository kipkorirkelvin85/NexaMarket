package com.example.backend.payment.daraja.dto;

public record DarajaStkPushResponse(
        String MerchantRequestID,
        String CheckoutRequestID,
        String ResponseCode,
        String ResponseDescription,
        String CustomerMessage
) {}
