package com.example.backend.agent.marketplace;

import com.example.backend.agent.marketplace.dto.AgentMarketProductResponse;
import com.example.backend.agent.marketplace.dto.AgentPromotionSummaryResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/agent")
@PreAuthorize("hasRole('AGENT')")
public class AgentMarketplaceController {
    private final AgentMarketplaceService service;

    public AgentMarketplaceController(AgentMarketplaceService service) {
        this.service = service;
    }

    @GetMapping("/marketplace/products")
    public List<AgentMarketProductResponse> list(@AuthenticationPrincipal Jwt jwt, @RequestParam(required = false) String category) {
        return service.list(jwt, category);
    }

    @GetMapping("/marketplace/products/{slug}")
    public AgentMarketProductResponse one(@AuthenticationPrincipal Jwt jwt, @PathVariable String slug) {
        return service.one(jwt, slug);
    }

    @GetMapping("/marketplace/summary")
    public AgentPromotionSummaryResponse summary(@AuthenticationPrincipal Jwt jwt) {
        return service.summary(jwt);
    }

    @GetMapping("/promotions")
    public List<AgentMarketProductResponse> saved(@AuthenticationPrincipal Jwt jwt) {
        return service.saved(jwt);
    }

    @PostMapping("/promotions/{productId}")
    public AgentMarketProductResponse save(@AuthenticationPrincipal Jwt jwt, @PathVariable Long productId) {
        return service.save(jwt, productId);
    }

    @DeleteMapping("/promotions/{productId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@AuthenticationPrincipal Jwt jwt, @PathVariable Long productId) {
        service.remove(jwt, productId);
    }
}
