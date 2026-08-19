package com.example.backend.payment.daraja;

import com.example.backend.payment.daraja.dto.DarajaAccessTokenResponse;
import com.example.backend.payment.daraja.dto.DarajaStkQueryRequest;
import com.example.backend.payment.daraja.dto.DarajaStkQueryResponse;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Base64;

@Component
public class DarajaStkQueryClient {
    private static final DateTimeFormatter TIMESTAMP_FORMAT =
            DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final DarajaProperties properties;
    private final DarajaOAuthClient oauthClient;
    private final JsonMapper jsonMapper;
    private final HttpClient httpClient;

    public DarajaStkQueryClient(
            DarajaProperties properties,
            DarajaOAuthClient oauthClient,
            JsonMapper jsonMapper
    ) {
        this.properties = properties;
        this.oauthClient = oauthClient;
        this.jsonMapper = jsonMapper;
        this.httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_2)
                .connectTimeout(Duration.ofSeconds(15))
                .build();
    }

    public DarajaStkQueryResponse query(String checkoutRequestId) {
        if (checkoutRequestId == null || checkoutRequestId.isBlank()) {
            throw new IllegalArgumentException("CheckoutRequestID is required for Daraja STK Query.");
        }

        try {
            String timestamp = LocalDateTime.now(ZoneId.of("Africa/Nairobi"))
                    .format(TIMESTAMP_FORMAT);

            String shortcode = properties.shortcode().trim();
            String passwordSource = shortcode + properties.passkey().trim() + timestamp;
            String password = Base64.getEncoder()
                    .encodeToString(passwordSource.getBytes(StandardCharsets.UTF_8));

            DarajaAccessTokenResponse token = oauthClient.requestAccessToken();

            DarajaStkQueryRequest payload = new DarajaStkQueryRequest(
                    shortcode,
                    password,
                    timestamp,
                    checkoutRequestId.trim()
            );

            String baseUrl = properties.baseUrl().trim().replaceAll("/+$", "");

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/mpesa/stkpushquery/v1/query"))
                    .timeout(Duration.ofSeconds(30))
                    .header("Authorization", "Bearer " + token.accessToken())
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(
                            jsonMapper.writeValueAsString(payload)))
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request, HttpResponse.BodyHandlers.ofString());

            DarajaStkQueryResponse body = jsonMapper.readValue(
                    response.body(), DarajaStkQueryResponse.class);

            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                String providerMessage = body == null ? response.body()
                        : firstNonBlank(body.errorMessage(), body.ResultDesc(), body.ResponseDescription());
                throw new IllegalStateException(
                        "Daraja STK Query failed with HTTP " + response.statusCode()
                                + (providerMessage == null ? "." : ". " + providerMessage)
                );
            }

            if (body == null) {
                throw new IllegalStateException("Daraja STK Query returned an empty response.");
            }

            return body;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Daraja STK Query was interrupted.", ex);
        } catch (IllegalStateException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to query Daraja STK status.", ex);
        }
    }

    private String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) return value.trim();
        }
        return null;
    }
}
