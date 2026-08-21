package com.example.backend.agent.orders;

import com.example.backend.common.exception.ResourceNotFoundException;
import com.example.backend.finance.commission.AgentCommission;
import com.example.backend.finance.commission.AgentCommissionRepository;
import com.example.backend.profile.ProfileStatus;
import com.example.backend.profile.VerificationStatus;
import com.example.backend.profile.agent.AgentProfile;
import com.example.backend.profile.agent.AgentProfileRepository;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AgentGeneratedOrderService {

    private final AgentProfileRepository agents;
    private final AgentCommissionRepository commissions;

    public AgentGeneratedOrderService(
            AgentProfileRepository agents,
            AgentCommissionRepository commissions
    ) {
        this.agents = agents;
        this.commissions = commissions;
    }

    @Transactional(readOnly = true)
    public List<AgentGeneratedOrderResponse> orders(Jwt jwt) {
        AgentProfile agent = currentAgent(jwt);

        return commissions.findByAgentIdOrderByCreatedAtDesc(agent.getId())
                .stream()
                .map(this::response)
                .toList();
    }

    private AgentGeneratedOrderResponse response(AgentCommission commission) {
        var order = commission.getMarketplaceOrder();
        var sellerOrder = commission.getSellerOrder();

        return new AgentGeneratedOrderResponse(
                commission.getId(),
                order.getId(),
                order.getOrderNumber(),
                sellerOrder.getId(),
                sellerOrder.getSellerName(),
                commission.getReferralCodeSnapshot(),
                order.getStatus().name(),
                sellerOrder.getStatus().name(),
                order.getTotalAmount(),
                commission.getAmount(),
                commission.getCurrency(),
                commission.getStatus().name(),
                commission.getConfirmedAt(),
                commission.getAvailableAt(),
                commission.getPaidAt(),
                commission.getCreatedAt()
        );
    }

    private AgentProfile currentAgent(Jwt jwt) {
        AgentProfile agent = agents.findByUserId(Long.valueOf(jwt.getSubject()))
                .orElseThrow(() -> new ResourceNotFoundException("Agent profile not found."));

        if (agent.getVerificationStatus() != VerificationStatus.VERIFIED
                || agent.getStatus() != ProfileStatus.ACTIVE) {
            throw new IllegalStateException("Agent account must be active and verified.");
        }

        return agent;
    }
}
