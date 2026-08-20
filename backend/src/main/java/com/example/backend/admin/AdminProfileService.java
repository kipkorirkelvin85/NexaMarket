package com.example.backend.admin;

import com.example.backend.admin.dto.VerificationDecisionRequest;
import com.example.backend.common.exception.ResourceNotFoundException;
import com.example.backend.profile.VerificationStatus;
import com.example.backend.profile.agent.AgentProfile;
import com.example.backend.profile.agent.AgentProfileRepository;
import com.example.backend.profile.dto.AgentProfileResponse;
import com.example.backend.profile.dto.SellerProfileResponse;
import com.example.backend.profile.seller.SellerProfile;
import com.example.backend.profile.seller.SellerProfileRepository;
import com.example.backend.notification.NotificationService;
import com.example.backend.notification.NotificationSeverity;
import com.example.backend.notification.NotificationType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class AdminProfileService {

    private final SellerProfileRepository sellerProfileRepository;
    private final AgentProfileRepository agentProfileRepository;
    private final NotificationService notificationService;

    public AdminProfileService(
            SellerProfileRepository sellerProfileRepository,
            AgentProfileRepository agentProfileRepository,
            NotificationService notificationService
    ) {
        this.sellerProfileRepository = sellerProfileRepository;
        this.agentProfileRepository = agentProfileRepository;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public List<SellerProfileResponse> listSellers(VerificationStatus verificationStatus) {
        List<SellerProfile> profiles = verificationStatus == null
                ? sellerProfileRepository.findAll()
                : sellerProfileRepository.findAllByVerificationStatus(verificationStatus);
        return profiles.stream().map(this::toSellerResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<AgentProfileResponse> listAgents(VerificationStatus verificationStatus) {
        List<AgentProfile> profiles = verificationStatus == null
                ? agentProfileRepository.findAll()
                : agentProfileRepository.findAllByVerificationStatus(verificationStatus);
        return profiles.stream().map(this::toAgentResponse).toList();
    }

    @Transactional(readOnly = true)
    public SellerProfileResponse getSeller(Long sellerProfileId) {
        return toSellerResponse(sellerProfileRepository.findById(sellerProfileId)
                .orElseThrow(() -> new ResourceNotFoundException("Seller profile could not be found.")));
    }

    @Transactional(readOnly = true)
    public AgentProfileResponse getAgent(Long agentProfileId) {
        return toAgentResponse(agentProfileRepository.findById(agentProfileId)
                .orElseThrow(() -> new ResourceNotFoundException("Agent profile could not be found.")));
    }

    public SellerProfileResponse decideSellerVerification(Long sellerProfileId, VerificationDecisionRequest request) {
        validateDecision(request.verificationStatus());
        SellerProfile profile = sellerProfileRepository.findById(sellerProfileId)
                .orElseThrow(() -> new ResourceNotFoundException("Seller profile could not be found."));
        if (profile.getVerificationStatus() == request.verificationStatus()) return toSellerResponse(profile);
        profile.setVerificationStatus(request.verificationStatus());
        SellerProfile saved = sellerProfileRepository.saveAndFlush(profile);
        notificationService.notifyUser(saved.getUser().getId(), NotificationType.ACCOUNT,
                request.verificationStatus() == VerificationStatus.VERIFIED ? NotificationSeverity.SUCCESS : NotificationSeverity.ERROR,
                request.verificationStatus() == VerificationStatus.VERIFIED ? "Seller account verified" : "Seller verification declined",
                request.verificationStatus() == VerificationStatus.VERIFIED
                        ? "Your seller profile is verified and ready to use."
                        : "Your seller verification was declined. Review your profile before trying again.",
                "SELLER_PROFILE", saved.getId().toString(),
                request.verificationStatus() == VerificationStatus.VERIFIED ? "/seller/dashboard" : "/seller/verification-rejected",
                null, "seller-verification:" + saved.getId() + ":" + request.verificationStatus());
        return toSellerResponse(saved);
    }

    public AgentProfileResponse decideAgentVerification(Long agentProfileId, VerificationDecisionRequest request) {
        validateDecision(request.verificationStatus());
        AgentProfile profile = agentProfileRepository.findById(agentProfileId)
                .orElseThrow(() -> new ResourceNotFoundException("Agent profile could not be found."));
        if (profile.getVerificationStatus() == request.verificationStatus()) return toAgentResponse(profile);
        profile.setVerificationStatus(request.verificationStatus());
        AgentProfile saved = agentProfileRepository.saveAndFlush(profile);
        notificationService.notifyUser(saved.getUser().getId(), NotificationType.ACCOUNT,
                request.verificationStatus() == VerificationStatus.VERIFIED ? NotificationSeverity.SUCCESS : NotificationSeverity.ERROR,
                request.verificationStatus() == VerificationStatus.VERIFIED ? "Agent account verified" : "Agent verification declined",
                request.verificationStatus() == VerificationStatus.VERIFIED
                        ? "Your agent profile is verified and ready to use."
                        : "Your agent verification was declined. Review your profile before trying again.",
                "AGENT_PROFILE", saved.getId().toString(),
                request.verificationStatus() == VerificationStatus.VERIFIED ? "/agent/dashboard" : "/agent/verification-rejected",
                null, "agent-verification:" + saved.getId() + ":" + request.verificationStatus());
        return toAgentResponse(saved);
    }

    private static void validateDecision(VerificationStatus status) {
        if (status == VerificationStatus.PENDING) {
            throw new IllegalArgumentException("Admin verification decisions must be VERIFIED or REJECTED.");
        }
    }

    private SellerProfileResponse toSellerResponse(SellerProfile profile) {
        return new SellerProfileResponse(
                profile.getId(),
                profile.getUser().getId(),
                profile.getBusinessName(),
                profile.getBusinessDescription(),
                profile.getBusinessPhone(),
                profile.getCountry(),
                profile.getCity(),
                profile.getAddressLine(),
                profile.getVerificationStatus(),
                profile.getStatus(),
                profile.getCreatedAt(),
                profile.getUpdatedAt()
        );
    }

    private AgentProfileResponse toAgentResponse(AgentProfile profile) {
        return new AgentProfileResponse(
                profile.getId(),
                profile.getUser().getId(),
                profile.getAgentCode(),
                profile.getDisplayName(),
                profile.getPhoneNumber(),
                profile.getCity(),
                profile.getVerificationStatus(),
                profile.getStatus(),
                profile.getCreatedAt(),
                profile.getUpdatedAt()
        );
    }
}
