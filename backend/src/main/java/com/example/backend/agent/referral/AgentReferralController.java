package com.example.backend.agent.referral;

import com.example.backend.agent.referral.dto.AgentShareKitResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/agent/promotions")
@PreAuthorize("hasRole('AGENT')")
public class AgentReferralController {
    private final AgentReferralService service;

    public AgentReferralController(AgentReferralService service) {
        this.service = service;
    }

    @GetMapping("/{productId}/share-kit")
    public AgentShareKitResponse shareKit(@AuthenticationPrincipal Jwt jwt, @PathVariable Long productId) {
        return service.shareKit(jwt, productId);
    }
}
