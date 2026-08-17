package com.example.backend.payment.daraja;

import com.example.backend.payment.daraja.dto.DarajaAccessTokenResponse;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;

@Component
public class DarajaOAuthClient {

    private final DarajaProperties properties;
    private final JsonMapper jsonMapper;
    private final HttpClient httpClient;

    public DarajaOAuthClient(
            DarajaProperties properties,
            JsonMapper jsonMapper
    ) {
        this.properties = properties;
        this.jsonMapper = jsonMapper;

        this.httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_2)
                .connectTimeout(Duration.ofSeconds(15))
                .build();
    }

    public DarajaAccessTokenResponse requestAccessToken() {
        try {
            String credentials =
                    properties.consumerKey().trim()
                            + ":"
                            + properties.consumerSecret().trim();

            String basicAuth =
                    Base64.getEncoder()
                            .encodeToString(
                                    credentials.getBytes(StandardCharsets.UTF_8)
                            );

            String baseUrl =
                    properties.baseUrl()
                            .trim()
                            .replaceAll("/+$", "");

            URI uri = URI.create(
                    baseUrl
                            + "/oauth/v1/generate"
                            + "?grant_type=client_credentials"
            );

            HttpRequest request =
                    HttpRequest.newBuilder()
                            .uri(uri)
                            .timeout(Duration.ofSeconds(30))
                            .header(
                                    "Authorization",
                                    "Basic " + basicAuth
                            )
                            .header(
                                    "Accept",
                                    "application/json"
                            )
                            .GET()
                            .build();

            HttpResponse<String> response =
                    httpClient.send(
                            request,
                            HttpResponse.BodyHandlers.ofString()
                    );

            if (response.statusCode() < 200
                    || response.statusCode() >= 300) {

                throw new IllegalStateException(
                        "Daraja OAuth failed with HTTP "
                                + response.statusCode()
                                + "."
                );
            }

            if (response.body() == null
                    || response.body().isBlank()) {

                throw new IllegalStateException(
                        "Daraja OAuth returned an empty response."
                );
            }

            DarajaAccessTokenResponse token =
                    jsonMapper.readValue(
                            response.body(),
                            DarajaAccessTokenResponse.class
                    );

            if (token == null
                    || token.accessToken() == null
                    || token.accessToken().isBlank()) {

                throw new IllegalStateException(
                        "Daraja OAuth response did not contain an access token."
                );
            }

            return token;

        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "Daraja OAuth request was interrupted.",
                    ex
            );

        } catch (IllegalStateException ex) {
            throw ex;

        } catch (Exception ex) {
            throw new IllegalStateException(
                    "Unable to obtain Daraja OAuth access token.",
                    ex
            );
        }
    }
}
