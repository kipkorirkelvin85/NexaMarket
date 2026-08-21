package com.example.backend.agent.referral;

import com.example.backend.agent.referral.dto.AgentReferralDashboardResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/agent/referrals")
public class AgentReferralDashboardController {

    private final AgentReferralService service;

    public AgentReferralDashboardController(AgentReferralService service) {
        this.service = service;
    }

    @GetMapping
    public AgentReferralDashboardResponse referrals(
            @AuthenticationPrincipal Jwt jwt
    ) {
        return service.dashboard(jwt);
    }
}
