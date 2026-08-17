package com.example.backend.payment.daraja.dto;

public record DarajaAccessTokenResponse(
        String access_token,
        String expires_in
) {
    public String accessToken() {
        return access_token;
    }

    public String expiresIn() {
        return expires_in;
    }
}
