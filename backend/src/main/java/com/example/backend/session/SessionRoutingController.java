package com.example.backend.session;

import com.example.backend.session.dto.SessionRouteResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/session")
public class SessionRoutingController {

    private final SessionRoutingService sessionRoutingService;

    public SessionRoutingController(SessionRoutingService sessionRoutingService) {
        this.sessionRoutingService = sessionRoutingService;
    }

    @GetMapping("/route")
    public SessionRouteResponse route(@AuthenticationPrincipal Jwt jwt) {
        return sessionRoutingService.route(jwt);
    }
}
