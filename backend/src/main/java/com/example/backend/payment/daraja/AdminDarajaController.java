package com.example.backend.payment.daraja;

import com.example.backend.payment.daraja.dto.DarajaAccessTokenResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin/daraja")
@PreAuthorize("hasRole('ADMIN')")
public class AdminDarajaController {

    private final DarajaOAuthClient oauthClient;

    public AdminDarajaController(
            DarajaOAuthClient oauthClient
    ) {
        this.oauthClient = oauthClient;
    }

    @GetMapping("/oauth-check")
    public Map<String, Object> oauthCheck() {
        DarajaAccessTokenResponse response =
                oauthClient.requestAccessToken();

        return Map.of(
                "connected", true,
                "accessTokenPresent",
                response.accessToken() != null
                        && !response.accessToken().isBlank(),
                "expiresIn",
                response.expiresIn()
        );
    }
}
