package com.example.backend.finance;

import com.example.backend.common.exception.ResourceNotFoundException;
import com.example.backend.finance.commission.*;
import com.example.backend.finance.dto.FinanceOperationDtos.*;
import com.example.backend.finance.payout.*;
import com.example.backend.finance.wallet.*;
import com.example.backend.profile.ProfileStatus;
import com.example.backend.profile.VerificationStatus;
import com.example.backend.profile.agent.*;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.List;

@Service
public class AgentFinanceQueryService {
    private final AgentProfileRepository agents;private final AgentCommissionRepository commissions;private final AgentWalletRepository wallet;private final AgentPayoutRepository payouts;
    public AgentFinanceQueryService(AgentProfileRepository agents,AgentCommissionRepository commissions,AgentWalletRepository wallet,AgentPayoutRepository payouts){this.agents=agents;this.commissions=commissions;this.wallet=wallet;this.payouts=payouts;}
    @Transactional(readOnly=true) public List<CommissionResponse> commissions(Jwt jwt){Long id=current(jwt).getId();return commissions.findByAgentIdOrderByCreatedAtDesc(id).stream().map(this::commission).toList();}
    @Transactional(readOnly=true) public List<WalletEntryResponse> entries(Jwt jwt){return wallet.findByAgentIdOrderByOccurredAtDescIdDesc(current(jwt).getId()).stream().map(e->new WalletEntryResponse(e.getId(),e.getEntryType().name(),e.getAmount(),e.getCurrency(),e.getReference(),e.getNote(),e.getOccurredAt())).toList();}
    @Transactional(readOnly=true) public WalletSummaryResponse summary(Jwt jwt){Long id=current(jwt).getId();var cs=commissions.findByAgentIdOrderByCreatedAtDesc(id);BigDecimal pending=cs.stream().filter(c->c.getStatus()==AgentCommissionStatus.PENDING||c.getStatus()==AgentCommissionStatus.CONFIRMED).map(AgentCommission::getAmount).reduce(BigDecimal.ZERO,BigDecimal::add);BigDecimal lifetime=cs.stream().filter(c->c.getAvailableAt()!=null).map(AgentCommission::getAmount).reduce(BigDecimal.ZERO,BigDecimal::add);BigDecimal available=wallet.findByAgentIdOrderByOccurredAtDescIdDesc(id).stream().map(AgentWalletEntry::getAmount).reduce(BigDecimal.ZERO,BigDecimal::add);BigDecimal paid=payouts.findByAgentIdOrderByCreatedAtDesc(id).stream().filter(p->p.getStatus()==AgentPayoutStatus.PAID).map(AgentPayout::getAmount).reduce(BigDecimal.ZERO,BigDecimal::add);return new WalletSummaryResponse(available,pending,lifetime,paid);}
    private CommissionResponse commission(AgentCommission c){return new CommissionResponse(c.getId(),c.getSellerOrder().getId(),c.getMarketplaceOrder().getId(),c.getAgent().getId(),c.getAgentCodeSnapshot(),c.getReferralCodeSnapshot(),c.getAmount(),c.getCurrency(),c.getStatus().name(),c.getConfirmedAt(),c.getAvailableAt(),c.getPaidAt(),c.getCancelledAt(),c.getReversedAt(),c.getCreatedAt());}
    private AgentProfile current(Jwt jwt){AgentProfile a=agents.findByUserId(Long.valueOf(jwt.getSubject())).orElseThrow(()->new ResourceNotFoundException("Agent profile not found."));if(a.getVerificationStatus()!=VerificationStatus.VERIFIED||a.getStatus()!=ProfileStatus.ACTIVE)throw new IllegalStateException("Agent account must be active and verified.");return a;}
}
