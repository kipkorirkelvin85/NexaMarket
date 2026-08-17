package com.example.backend.payment.daraja;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.daraja")
public record DarajaProperties(
        String baseUrl,
        String consumerKey,
        String consumerSecret,
        String shortcode,
        String passkey,
        String callbackUrl,
        String transactionType
) {
    public DarajaProperties {
        require(baseUrl, "DARAJA_BASE_URL");
        require(consumerKey, "DARAJA_CONSUMER_KEY");
        require(consumerSecret, "DARAJA_CONSUMER_SECRET");
        require(shortcode, "DARAJA_SHORTCODE");
        require(passkey, "DARAJA_PASSKEY");
        require(callbackUrl, "DARAJA_CALLBACK_URL");
        require(transactionType, "DARAJA_TRANSACTION_TYPE");
    }

    private static void require(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(name + " is required.");
        }
    }
}
