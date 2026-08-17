package com.example.backend.profile.dto;

import java.util.Set;

public record MarketplaceProfileResponse(
        Long userId,
        String email,
        String firstName,
        String lastName,
        Set<String> roles,
        BuyerProfileResponse buyer,
        SellerProfileResponse seller,
        AgentProfileResponse agent
) {
}
