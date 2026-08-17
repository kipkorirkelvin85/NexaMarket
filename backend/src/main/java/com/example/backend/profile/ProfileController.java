package com.example.backend.profile;

import com.example.backend.profile.dto.AgentOnboardingRequest;
import com.example.backend.profile.dto.AgentProfileResponse;
import com.example.backend.profile.dto.BuyerOnboardingRequest;
import com.example.backend.profile.dto.BuyerProfileResponse;
import com.example.backend.profile.dto.MarketplaceProfileResponse;
import com.example.backend.profile.dto.SellerOnboardingRequest;
import com.example.backend.profile.dto.SellerProfileResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class ProfileController {

    private final ProfileService profileService;

    public ProfileController(ProfileService profileService) {
        this.profileService = profileService;
    }

    @GetMapping("/profiles/me")
    public MarketplaceProfileResponse getMyMarketplaceProfile(@AuthenticationPrincipal Jwt jwt) {
        return profileService.getMarketplaceProfile(jwt);
    }

    @PostMapping("/onboarding/buyer")
    @PreAuthorize("hasRole('BUYER')")
    @ResponseStatus(HttpStatus.CREATED)
    public BuyerProfileResponse onboardBuyer(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody BuyerOnboardingRequest request
    ) {
        return profileService.onboardBuyer(jwt, request);
    }

    @GetMapping("/profiles/buyer/me")
    @PreAuthorize("hasRole('BUYER')")
    public BuyerProfileResponse getBuyerProfile(@AuthenticationPrincipal Jwt jwt) {
        return profileService.getBuyerProfile(jwt);
    }

    @PutMapping("/profiles/buyer/me")
    @PreAuthorize("hasRole('BUYER')")
    public BuyerProfileResponse updateBuyerProfile(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody BuyerOnboardingRequest request
    ) {
        return profileService.updateBuyerProfile(jwt, request);
    }

    @PostMapping("/onboarding/seller")
    @PreAuthorize("hasRole('SELLER')")
    @ResponseStatus(HttpStatus.CREATED)
    public SellerProfileResponse onboardSeller(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody SellerOnboardingRequest request
    ) {
        return profileService.onboardSeller(jwt, request);
    }

    @GetMapping("/profiles/seller/me")
    @PreAuthorize("hasRole('SELLER')")
    public SellerProfileResponse getSellerProfile(@AuthenticationPrincipal Jwt jwt) {
        return profileService.getSellerProfile(jwt);
    }

    @PutMapping("/profiles/seller/me")
    @PreAuthorize("hasRole('SELLER')")
    public SellerProfileResponse updateSellerProfile(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody SellerOnboardingRequest request
    ) {
        return profileService.updateSellerProfile(jwt, request);
    }

    @PostMapping("/onboarding/agent")
    @PreAuthorize("hasRole('AGENT')")
    @ResponseStatus(HttpStatus.CREATED)
    public AgentProfileResponse onboardAgent(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody AgentOnboardingRequest request
    ) {
        return profileService.onboardAgent(jwt, request);
    }

    @GetMapping("/profiles/agent/me")
    @PreAuthorize("hasRole('AGENT')")
    public AgentProfileResponse getAgentProfile(@AuthenticationPrincipal Jwt jwt) {
        return profileService.getAgentProfile(jwt);
    }

    @PutMapping("/profiles/agent/me")
    @PreAuthorize("hasRole('AGENT')")
    public AgentProfileResponse updateAgentProfile(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody AgentOnboardingRequest request
    ) {
        return profileService.updateAgentProfile(jwt, request);
    }
}
