package com.example.backend.profile;

import com.example.backend.common.exception.ResourceNotFoundException;
import com.example.backend.profile.agent.AgentProfile;
import com.example.backend.profile.agent.AgentProfileRepository;
import com.example.backend.profile.buyer.BuyerProfile;
import com.example.backend.profile.buyer.BuyerProfileRepository;
import com.example.backend.profile.dto.AgentOnboardingRequest;
import com.example.backend.profile.dto.AgentProfileResponse;
import com.example.backend.profile.dto.BuyerOnboardingRequest;
import com.example.backend.profile.dto.BuyerProfileResponse;
import com.example.backend.profile.dto.MarketplaceProfileResponse;
import com.example.backend.profile.dto.SellerOnboardingRequest;
import com.example.backend.profile.dto.SellerProfileResponse;
import com.example.backend.profile.seller.SellerProfile;
import com.example.backend.profile.seller.SellerProfileRepository;
import com.example.backend.user.User;
import com.example.backend.user.UserRepository;
import com.example.backend.notification.NotificationService;
import com.example.backend.notification.NotificationSeverity;
import com.example.backend.notification.NotificationType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional
public class ProfileService {

    private static final char[] AGENT_CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789".toCharArray();
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final BuyerProfileRepository buyerProfileRepository;
    private final SellerProfileRepository sellerProfileRepository;
    private final AgentProfileRepository agentProfileRepository;
    private final NotificationService notificationService;

    public ProfileService(
            UserRepository userRepository,
            BuyerProfileRepository buyerProfileRepository,
            SellerProfileRepository sellerProfileRepository,
            AgentProfileRepository agentProfileRepository,
            NotificationService notificationService
    ) {
        this.userRepository = userRepository;
        this.buyerProfileRepository = buyerProfileRepository;
        this.sellerProfileRepository = sellerProfileRepository;
        this.agentProfileRepository = agentProfileRepository;
        this.notificationService = notificationService;
    }

    public BuyerProfileResponse onboardBuyer(Jwt jwt, BuyerOnboardingRequest request) {
        User user = currentUser(jwt);
        if (buyerProfileRepository.existsByUserId(user.getId())) {
            throw new ProfileAlreadyExistsException("Buyer profile already exists for this account.");
        }

        BuyerProfile profile = new BuyerProfile();
        profile.setUser(user);
        profile.setPreferredCity(normalizeNullable(request.preferredCity()));
        profile.setMarketingOptIn(request.marketingOptIn());
        return toBuyerResponse(buyerProfileRepository.saveAndFlush(profile));
    }

    @Transactional(readOnly = true)
    public BuyerProfileResponse getBuyerProfile(Jwt jwt) {
        User user = currentUser(jwt);
        return buyerProfileRepository.findByUserId(user.getId())
                .map(this::toBuyerResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Buyer profile has not been created yet."));
    }

    public BuyerProfileResponse updateBuyerProfile(Jwt jwt, BuyerOnboardingRequest request) {
        User user = currentUser(jwt);
        BuyerProfile profile = buyerProfileRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Buyer profile has not been created yet."));
        profile.setPreferredCity(normalizeNullable(request.preferredCity()));
        profile.setMarketingOptIn(request.marketingOptIn());
        return toBuyerResponse(buyerProfileRepository.saveAndFlush(profile));
    }

    public SellerProfileResponse onboardSeller(Jwt jwt, SellerOnboardingRequest request) {
        User user = currentUser(jwt);
        if (sellerProfileRepository.existsByUserId(user.getId())) {
            throw new ProfileAlreadyExistsException("Seller profile already exists for this account.");
        }

        SellerProfile profile = new SellerProfile();
        profile.setUser(user);
        applySeller(profile, request);
        profile.setVerificationStatus(VerificationStatus.PENDING);
        profile.setStatus(ProfileStatus.ACTIVE);
        SellerProfile saved = sellerProfileRepository.saveAndFlush(profile);
        notificationService.notifyActiveAdmins(NotificationType.ACCOUNT, NotificationSeverity.WARNING,
                "Seller verification pending", saved.getBusinessName() + " submitted a seller profile for verification.",
                "SELLER_PROFILE", saved.getId().toString(), "/admin/sellers", null,
                "seller-verification-pending:" + saved.getId());
        return toSellerResponse(saved);
    }

    @Transactional(readOnly = true)
    public SellerProfileResponse getSellerProfile(Jwt jwt) {
        User user = currentUser(jwt);
        return sellerProfileRepository.findByUserId(user.getId())
                .map(this::toSellerResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Seller profile has not been created yet."));
    }

    public SellerProfileResponse updateSellerProfile(Jwt jwt, SellerOnboardingRequest request) {
        User user = currentUser(jwt);
        SellerProfile profile = sellerProfileRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Seller profile has not been created yet."));
        applySeller(profile, request);
        return toSellerResponse(sellerProfileRepository.saveAndFlush(profile));
    }

    public AgentProfileResponse onboardAgent(Jwt jwt, AgentOnboardingRequest request) {
        User user = currentUser(jwt);
        if (agentProfileRepository.existsByUserId(user.getId())) {
            throw new ProfileAlreadyExistsException("Agent profile already exists for this account.");
        }

        AgentProfile profile = new AgentProfile();
        profile.setUser(user);
        profile.setAgentCode(generateUniqueAgentCode());
        profile.setDisplayName(request.displayName().trim());
        profile.setPhoneNumber(request.phoneNumber().trim());
        profile.setCity(request.city().trim());
        profile.setVerificationStatus(VerificationStatus.PENDING);
        profile.setStatus(ProfileStatus.ACTIVE);
        AgentProfile saved = agentProfileRepository.saveAndFlush(profile);
        notificationService.notifyActiveAdmins(NotificationType.ACCOUNT, NotificationSeverity.WARNING,
                "Agent verification pending", saved.getDisplayName() + " submitted an agent profile for verification.",
                "AGENT_PROFILE", saved.getId().toString(), "/admin/agents", null,
                "agent-verification-pending:" + saved.getId());
        return toAgentResponse(saved);
    }

    @Transactional(readOnly = true)
    public AgentProfileResponse getAgentProfile(Jwt jwt) {
        User user = currentUser(jwt);
        return agentProfileRepository.findByUserId(user.getId())
                .map(this::toAgentResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Agent profile has not been created yet."));
    }

    public AgentProfileResponse updateAgentProfile(Jwt jwt, AgentOnboardingRequest request) {
        User user = currentUser(jwt);
        AgentProfile profile = agentProfileRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Agent profile has not been created yet."));
        profile.setDisplayName(request.displayName().trim());
        profile.setPhoneNumber(request.phoneNumber().trim());
        profile.setCity(request.city().trim());
        return toAgentResponse(agentProfileRepository.saveAndFlush(profile));
    }

    @Transactional(readOnly = true)
    public MarketplaceProfileResponse getMarketplaceProfile(Jwt jwt) {
        User user = currentUser(jwt);
        Set<String> roles = user.getRoles().stream()
                .map(role -> role.getName().name())
                .collect(Collectors.toUnmodifiableSet());

        BuyerProfileResponse buyer = buyerProfileRepository.findByUserId(user.getId()).map(this::toBuyerResponse).orElse(null);
        SellerProfileResponse seller = sellerProfileRepository.findByUserId(user.getId()).map(this::toSellerResponse).orElse(null);
        AgentProfileResponse agent = agentProfileRepository.findByUserId(user.getId()).map(this::toAgentResponse).orElse(null);

        return new MarketplaceProfileResponse(
                user.getId(), user.getEmail(), user.getFirstName(), user.getLastName(), roles, buyer, seller, agent
        );
    }

    private User currentUser(Jwt jwt) {
        Long userId;
        try {
            userId = Long.valueOf(jwt.getSubject());
        } catch (NumberFormatException ex) {
            throw new ResourceNotFoundException("Authenticated user could not be resolved.");
        }
        return userRepository.findWithRolesById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user no longer exists."));
    }

    private void applySeller(SellerProfile profile, SellerOnboardingRequest request) {
        profile.setBusinessName(request.businessName().trim());
        profile.setBusinessDescription(normalizeNullable(request.businessDescription()));
        profile.setBusinessPhone(request.businessPhone().trim());
        profile.setCountry(request.country().trim());
        profile.setCity(request.city().trim());
        profile.setAddressLine(normalizeNullable(request.addressLine()));
    }

    private String generateUniqueAgentCode() {
        for (int attempt = 0; attempt < 20; attempt++) {
            StringBuilder code = new StringBuilder("AGT-");
            for (int i = 0; i < 8; i++) {
                code.append(AGENT_CODE_ALPHABET[SECURE_RANDOM.nextInt(AGENT_CODE_ALPHABET.length)]);
            }
            String candidate = code.toString();
            if (!agentProfileRepository.existsByAgentCode(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("Could not generate a unique agent code.");
    }

    private String normalizeNullable(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private BuyerProfileResponse toBuyerResponse(BuyerProfile profile) {
        return new BuyerProfileResponse(
                profile.getId(), profile.getUser().getId(), profile.getPreferredCity(), profile.isMarketingOptIn(),
                profile.getCreatedAt(), profile.getUpdatedAt()
        );
    }

    private SellerProfileResponse toSellerResponse(SellerProfile profile) {
        return new SellerProfileResponse(
                profile.getId(), profile.getUser().getId(), profile.getBusinessName(), profile.getBusinessDescription(),
                profile.getBusinessPhone(), profile.getCountry(), profile.getCity(), profile.getAddressLine(),
                profile.getVerificationStatus(), profile.getStatus(), profile.getCreatedAt(), profile.getUpdatedAt()
        );
    }

    private AgentProfileResponse toAgentResponse(AgentProfile profile) {
        return new AgentProfileResponse(
                profile.getId(), profile.getUser().getId(), profile.getAgentCode(), profile.getDisplayName(),
                profile.getPhoneNumber(), profile.getCity(), profile.getVerificationStatus(), profile.getStatus(),
                profile.getCreatedAt(), profile.getUpdatedAt()
        );
    }
}
