package com.example.backend.agent.orders;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/agent/orders-generated")
public class AgentGeneratedOrderController {

    private final AgentGeneratedOrderService service;

    public AgentGeneratedOrderController(AgentGeneratedOrderService service) {
        this.service = service;
    }

    @GetMapping
    public List<AgentGeneratedOrderResponse> orders(
            @AuthenticationPrincipal Jwt jwt
    ) {
        return service.orders(jwt);
    }
}
