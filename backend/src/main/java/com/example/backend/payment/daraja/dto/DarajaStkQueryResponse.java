package com.example.backend.payment.daraja.dto;

public record DarajaStkQueryResponse(
        String ResponseCode,
        String ResponseDescription,
        String MerchantRequestID,
        String CheckoutRequestID,
        String ResultCode,
        String ResultDesc,
        String errorCode,
        String errorMessage
) {
    public boolean accepted() {
        return "0".equals(ResponseCode);
    }

    public Integer numericResultCode() {
        if (ResultCode == null || ResultCode.isBlank()) return null;
        try {
            return Integer.valueOf(ResultCode.trim());
        } catch (NumberFormatException ignored) {
            return null;
        }
    }
}
