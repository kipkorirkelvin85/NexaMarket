package com.example.backend.admin;

import com.example.backend.admin.dto.VerificationDecisionRequest;
import com.example.backend.profile.VerificationStatus;
import com.example.backend.profile.dto.AgentProfileResponse;
import com.example.backend.profile.dto.SellerProfileResponse;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminProfileController {

    private final AdminProfileService adminProfileService;

    public AdminProfileController(AdminProfileService adminProfileService) {
        this.adminProfileService = adminProfileService;
    }

    @GetMapping("/sellers")
    public List<SellerProfileResponse> listSellers(
            @RequestParam(required = false) VerificationStatus verificationStatus
    ) {
        return adminProfileService.listSellers(verificationStatus);
    }

    @PatchMapping("/sellers/{sellerProfileId}/verification")
    public SellerProfileResponse decideSellerVerification(
            @PathVariable Long sellerProfileId,
            @Valid @RequestBody VerificationDecisionRequest request
    ) {
        return adminProfileService.decideSellerVerification(sellerProfileId, request);
    }

    @GetMapping("/agents")
    public List<AgentProfileResponse> listAgents(
            @RequestParam(required = false) VerificationStatus verificationStatus
    ) {
        return adminProfileService.listAgents(verificationStatus);
    }

    @PatchMapping("/agents/{agentProfileId}/verification")
    public AgentProfileResponse decideAgentVerification(
            @PathVariable Long agentProfileId,
            @Valid @RequestBody VerificationDecisionRequest request
    ) {
        return adminProfileService.decideAgentVerification(agentProfileId, request);
    }
}
