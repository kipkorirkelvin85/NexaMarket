package com.example.backend.payment.daraja;

import com.example.backend.payment.daraja.dto.*;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.Base64;

@Component
public class DarajaStkClient {
    private static final DateTimeFormatter TIMESTAMP_FORMAT =
            DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final DarajaProperties properties;
    private final DarajaOAuthClient oauthClient;
    private final JsonMapper jsonMapper;
    private final HttpClient httpClient;

    public DarajaStkClient(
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

    public DarajaStkPushResponse push(String phoneNumber, long amount, String accountReference) {
        try {
            String timestamp = LocalDateTime.now(ZoneId.of("Africa/Nairobi"))
                    .format(TIMESTAMP_FORMAT);

            String passwordSource = properties.shortcode().trim()
                    + properties.passkey().trim()
                    + timestamp;

            String password = Base64.getEncoder()
                    .encodeToString(passwordSource.getBytes(StandardCharsets.UTF_8));

            DarajaAccessTokenResponse token = oauthClient.requestAccessToken();

            DarajaStkPushRequest payload = new DarajaStkPushRequest(
                    properties.shortcode().trim(),
                    password,
                    timestamp,
                    properties.transactionType().trim(),
                    Long.toString(amount),
                    phoneNumber,
                    properties.shortcode().trim(),
                    phoneNumber,
                    properties.callbackUrl().trim(),
                    accountReference,
                    "NexaMarket payment"
            );

            String baseUrl = properties.baseUrl().trim().replaceAll("/+$", "");

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/mpesa/stkpush/v1/processrequest"))
                    .timeout(Duration.ofSeconds(30))
                    .header("Authorization", "Bearer " + token.accessToken())
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(
                            jsonMapper.writeValueAsString(payload)))
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new IllegalStateException(
                        "Daraja STK Push failed with HTTP "
                                + response.statusCode()
                                + ". Response: "
                                + response.body()
                );
            }

            DarajaStkPushResponse stk = jsonMapper.readValue(
                    response.body(), DarajaStkPushResponse.class);

            if (stk == null || stk.CheckoutRequestID() == null
                    || stk.CheckoutRequestID().isBlank()) {
                throw new IllegalStateException(
                        "Daraja STK Push response did not contain CheckoutRequestID.");
            }

            return stk;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Daraja STK Push was interrupted.", ex);
        } catch (IllegalStateException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to submit Daraja STK Push.", ex);
        }
    }
}
