package com.example.backend.payment.daraja.dto;

import java.util.List;

public record DarajaStkCallbackRequest(Body Body) {
    public record Body(StkCallback stkCallback) {}
    public record StkCallback(
            String MerchantRequestID,
            String CheckoutRequestID,
            Integer ResultCode,
            String ResultDesc,
            CallbackMetadata CallbackMetadata
    ) {}
    public record CallbackMetadata(List<Item> Item) {}
    public record Item(String Name, Object Value) {}

    public String metadataReceiptNumber() {
        if (Body == null || Body.stkCallback() == null
                || Body.stkCallback().CallbackMetadata() == null
                || Body.stkCallback().CallbackMetadata().Item() == null) {
            return null;
        }

        return Body.stkCallback().CallbackMetadata().Item().stream()
                .filter(item -> item != null
                        && "MpesaReceiptNumber".equals(item.Name()))
                .map(Item::Value)
                .filter(value -> value != null)
                .map(Object::toString)
                .findFirst()
                .orElse(null);
    }
}
