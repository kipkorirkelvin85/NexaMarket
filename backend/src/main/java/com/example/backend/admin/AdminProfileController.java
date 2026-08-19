package com.example.backend.admin;

import com.example.backend.audit.AdminAuditService;
import com.example.backend.admin.dto.VerificationDecisionRequest;
import com.example.backend.profile.VerificationStatus;
import com.example.backend.profile.dto.AgentProfileResponse;
import com.example.backend.profile.dto.SellerProfileResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminProfileController {
    private final AdminProfileService adminProfileService;
    private final AdminAuditService audit;

    public AdminProfileController(AdminProfileService adminProfileService, AdminAuditService audit) {
        this.adminProfileService = adminProfileService;
        this.audit = audit;
    }

    @GetMapping("/sellers")
    public List<SellerProfileResponse> listSellers(@RequestParam(required = false) VerificationStatus verificationStatus) {
        return adminProfileService.listSellers(verificationStatus);
    }

    @PatchMapping("/sellers/{sellerProfileId}/verification")
    public SellerProfileResponse decideSellerVerification(
            @AuthenticationPrincipal Jwt jwt,
            HttpServletRequest http,
            @PathVariable Long sellerProfileId,
            @Valid @RequestBody VerificationDecisionRequest request
    ) {
        SellerProfileResponse before = adminProfileService.getSeller(sellerProfileId);
        SellerProfileResponse after = adminProfileService.decideSellerVerification(sellerProfileId, request);
        audit.record(jwt,http,"SELLER_VERIFICATION_DECISION","SELLER_PROFILE",sellerProfileId,before,after,
                AdminAuditService.metadata("verificationStatus",after.verificationStatus()));
        return after;
    }

    @GetMapping("/agents")
    public List<AgentProfileResponse> listAgents(@RequestParam(required = false) VerificationStatus verificationStatus) {
        return adminProfileService.listAgents(verificationStatus);
    }

    @PatchMapping("/agents/{agentProfileId}/verification")
    public AgentProfileResponse decideAgentVerification(
            @AuthenticationPrincipal Jwt jwt,
            HttpServletRequest http,
            @PathVariable Long agentProfileId,
            @Valid @RequestBody VerificationDecisionRequest request
    ) {
        AgentProfileResponse before = adminProfileService.getAgent(agentProfileId);
        AgentProfileResponse after = adminProfileService.decideAgentVerification(agentProfileId, request);
        audit.record(jwt,http,"AGENT_VERIFICATION_DECISION","AGENT_PROFILE",agentProfileId,before,after,
                AdminAuditService.metadata("verificationStatus",after.verificationStatus()));
        return after;
    }
}
