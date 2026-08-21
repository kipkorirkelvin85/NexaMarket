package com.example.backend.finance;

import com.example.backend.common.exception.ResourceNotFoundException;
import com.example.backend.finance.commission.AgentCommission;
import com.example.backend.finance.commission.AgentCommissionRepository;
import com.example.backend.finance.commission.AgentCommissionStatus;
import com.example.backend.finance.dto.FinanceOperationDtos.AgentCommissionBreakdownResponse;
import com.example.backend.finance.dto.FinanceOperationDtos.WalletEntryResponse;
import com.example.backend.finance.dto.FinanceOperationDtos.WalletSummaryResponse;
import com.example.backend.finance.payout.AgentPayoutCommission;
import com.example.backend.finance.payout.AgentPayoutCommissionRepository;
import com.example.backend.finance.payout.AgentPayoutRepository;
import com.example.backend.finance.payout.AgentPayoutStatus;
import com.example.backend.finance.wallet.AgentWalletEntry;
import com.example.backend.finance.wallet.AgentWalletRepository;
import com.example.backend.profile.ProfileStatus;
import com.example.backend.profile.VerificationStatus;
import com.example.backend.profile.agent.AgentProfile;
import com.example.backend.profile.agent.AgentProfileRepository;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class AgentFinanceQueryService {

    private final AgentProfileRepository agents;
    private final AgentCommissionRepository commissions;
    private final AgentWalletRepository wallet;
    private final AgentPayoutRepository payouts;
    private final AgentPayoutCommissionRepository allocations;

    public AgentFinanceQueryService(
            AgentProfileRepository agents,
            AgentCommissionRepository commissions,
            AgentWalletRepository wallet,
            AgentPayoutRepository payouts,
            AgentPayoutCommissionRepository allocations
    ) {
        this.agents = agents;
        this.commissions = commissions;
        this.wallet = wallet;
        this.payouts = payouts;
        this.allocations = allocations;
    }

    @Transactional(readOnly = true)
    public List<AgentCommissionBreakdownResponse> commissions(Jwt jwt) {
        Long agentId = current(jwt).getId();

        return commissions
                .findByAgentIdOrderByCreatedAtDesc(agentId)
                .stream()
                .map(this::commission)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<WalletEntryResponse> entries(Jwt jwt) {
        return wallet
                .findByAgentIdOrderByOccurredAtDescIdDesc(current(jwt).getId())
                .stream()
                .map(e -> new WalletEntryResponse(
                        e.getId(),
                        e.getEntryType().name(),
                        e.getAmount(),
                        e.getCurrency(),
                        e.getReference(),
                        e.getNote(),
                        e.getOccurredAt()
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public WalletSummaryResponse summary(Jwt jwt) {

        Long agentId = current(jwt).getId();

        var agentCommissions =
                commissions.findByAgentIdOrderByCreatedAtDesc(agentId);

        BigDecimal pending = agentCommissions.stream()
                .filter(c ->
                        c.getStatus() == AgentCommissionStatus.PENDING ||
                        c.getStatus() == AgentCommissionStatus.CONFIRMED
                )
                .map(AgentCommission::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal lifetime = agentCommissions.stream()
                .filter(c -> c.getAvailableAt() != null)
                .map(AgentCommission::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal ledgerBalance = wallet
                .findByAgentIdOrderByOccurredAtDescIdDesc(agentId)
                .stream()
                .map(AgentWalletEntry::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal reserved = payouts
                .findByAgentIdOrderByCreatedAtDesc(agentId)
                .stream()
                .filter(p ->
                        p.getStatus() == AgentPayoutStatus.REQUESTED ||
                        p.getStatus() == AgentPayoutStatus.PROCESSING
                )
                .map(p -> p.getAmount())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal spendable = ledgerBalance.subtract(reserved);

        BigDecimal paid = payouts
                .findByAgentIdOrderByCreatedAtDesc(agentId)
                .stream()
                .filter(p -> p.getStatus() == AgentPayoutStatus.PAID)
                .map(p -> p.getAmount())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new WalletSummaryResponse(
                spendable,
                pending,
                lifetime,
                paid
        );
    }

    private AgentCommissionBreakdownResponse commission(AgentCommission c) {

        List<AgentPayoutCommission> commissionAllocations =
                allocations.findByCommissionId(c.getId());

        BigDecimal paidAmount = commissionAllocations.stream()
                .filter(a ->
                        a.getPayout().getStatus() == AgentPayoutStatus.PAID
                )
                .map(AgentPayoutCommission::getAllocatedAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal reservedAmount = commissionAllocations.stream()
                .filter(a ->
                        a.getPayout().getStatus() == AgentPayoutStatus.REQUESTED ||
                        a.getPayout().getStatus() == AgentPayoutStatus.PROCESSING
                )
                .map(AgentPayoutCommission::getAllocatedAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal remainingAmount =
                c.getAmount()
                        .subtract(paidAmount)
                        .subtract(reservedAmount);

        if (remainingAmount.signum() < 0) {
            remainingAmount = BigDecimal.ZERO;
        }

        String displayStatus = displayStatus(
                c,
                paidAmount,
                reservedAmount,
                remainingAmount
        );

        return new AgentCommissionBreakdownResponse(
                c.getId(),
                c.getSellerOrder().getId(),
                c.getMarketplaceOrder().getId(),
                c.getAmount(),
                c.getCurrency(),
                c.getStatus().name(),
                displayStatus,
                paidAmount,
                reservedAmount,
                remainingAmount,
                c.getConfirmedAt(),
                c.getAvailableAt(),
                c.getPaidAt(),
                c.getCreatedAt()
        );
    }

    private String displayStatus(
            AgentCommission commission,
            BigDecimal paidAmount,
            BigDecimal reservedAmount,
            BigDecimal remainingAmount
    ) {

        if (commission.getStatus() != AgentCommissionStatus.AVAILABLE) {
            return commission.getStatus().name();
        }

        if (paidAmount.compareTo(commission.getAmount()) >= 0) {
            return "PAID";
        }

        if (paidAmount.signum() > 0) {
            return "PARTIALLY_PAID";
        }

        if (reservedAmount.signum() > 0) {
            return remainingAmount.signum() == 0
                    ? "RESERVED"
                    : "PARTIALLY_RESERVED";
        }

        return "AVAILABLE";
    }

    private AgentProfile current(Jwt jwt) {

        AgentProfile agent = agents
                .findByUserId(Long.valueOf(jwt.getSubject()))
                .orElseThrow(
                        () -> new ResourceNotFoundException(
                                "Agent profile not found."
                        )
                );

        if (
                agent.getVerificationStatus() != VerificationStatus.VERIFIED ||
                agent.getStatus() != ProfileStatus.ACTIVE
        ) {
            throw new IllegalStateException(
                    "Agent account must be active and verified."
            );
        }

        return agent;
    }
}
