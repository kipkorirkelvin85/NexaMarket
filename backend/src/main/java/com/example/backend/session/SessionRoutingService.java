package com.example.backend.session;

import com.example.backend.common.exception.ResourceNotFoundException;
import com.example.backend.profile.agent.AgentProfileRepository;
import com.example.backend.profile.buyer.BuyerProfileRepository;
import com.example.backend.profile.seller.SellerProfileRepository;
import com.example.backend.role.RoleName;
import com.example.backend.session.dto.SessionRouteResponse;
import com.example.backend.user.User;
import com.example.backend.user.UserRepository;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class SessionRoutingService {

    private final UserRepository userRepository;
    private final BuyerProfileRepository buyerProfileRepository;
    private final SellerProfileRepository sellerProfileRepository;
    private final AgentProfileRepository agentProfileRepository;

    public SessionRoutingService(
            UserRepository userRepository,
            BuyerProfileRepository buyerProfileRepository,
            SellerProfileRepository sellerProfileRepository,
            AgentProfileRepository agentProfileRepository
    ) {
        this.userRepository = userRepository;
        this.buyerProfileRepository = buyerProfileRepository;
        this.sellerProfileRepository = sellerProfileRepository;
        this.agentProfileRepository = agentProfileRepository;
    }

    @Transactional(readOnly = true)
    public SessionRouteResponse route(Jwt jwt) {
        Long userId = Long.valueOf(jwt.getSubject());
        User user = userRepository.findWithRolesById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User account could not be found."));

        Set<RoleName> roleNames = user.getRoles().stream().map(role -> role.getName()).collect(Collectors.toSet());
        Set<String> roles = roleNames.stream().map(Enum::name).collect(Collectors.toSet());
        Map<String, String> roleRoutes = new LinkedHashMap<>();

        if (roleNames.contains(RoleName.ADMIN)) {
            roleRoutes.put(RoleName.ADMIN.name(), "/admin/dashboard");
        }
        if (roleNames.contains(RoleName.SELLER)) {
            roleRoutes.put(RoleName.SELLER.name(), sellerRoute(userId));
        }
        if (roleNames.contains(RoleName.AGENT)) {
            roleRoutes.put(RoleName.AGENT.name(), agentRoute(userId));
        }
        if (roleNames.contains(RoleName.BUYER)) {
            roleRoutes.put(RoleName.BUYER.name(), buyerRoute(userId));
        }

        String recommendedRoute = roleRoutes.getOrDefault(RoleName.ADMIN.name(),
                roleRoutes.getOrDefault(RoleName.SELLER.name(),
                        roleRoutes.getOrDefault(RoleName.AGENT.name(),
                                roleRoutes.getOrDefault(RoleName.BUYER.name(), "/"))));

        return new SessionRouteResponse(roles, recommendedRoute, Map.copyOf(roleRoutes));
    }

    private String buyerRoute(Long userId) {
        return buyerProfileRepository.existsByUserId(userId) ? "/marketplace" : "/buyer/onboarding";
    }

    private String sellerRoute(Long userId) {
        return sellerProfileRepository.findByUserId(userId)
                .map(profile -> switch (profile.getVerificationStatus()) {
                    case PENDING -> "/seller/pending-verification";
                    case VERIFIED -> "/seller/dashboard";
                    case REJECTED -> "/seller/verification-rejected";
                })
                .orElse("/seller/onboarding");
    }

    private String agentRoute(Long userId) {
        return agentProfileRepository.findByUserId(userId)
                .map(profile -> switch (profile.getVerificationStatus()) {
                    case PENDING -> "/agent/pending-verification";
                    case VERIFIED -> "/agent/dashboard";
                    case REJECTED -> "/agent/verification-rejected";
                })
                .orElse("/agent/onboarding");
    }
}
