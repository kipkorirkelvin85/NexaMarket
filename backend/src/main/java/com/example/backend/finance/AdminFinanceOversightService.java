package com.example.backend.finance;

import com.example.backend.finance.commission.*;
import com.example.backend.finance.dto.AdminFinanceOversightDtos.*;
import com.example.backend.finance.payout.*;
import com.example.backend.finance.settlement.*;
import com.example.backend.finance.wallet.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.*;

@Service
@Transactional(readOnly = true)
public class AdminFinanceOversightService {
    private final AgentCommissionRepository commissions;
    private final AgentPayoutRepository payouts;
    private final SellerSettlementRepository settlements;
    private final AgentWalletRepository wallet;
    private final AgentPayoutCommissionRepository payoutCommissions;
    private final AgentPayoutEventRepository payoutEvents;
    private final SellerSettlementEventRepository settlementEvents;
    private final AgentCommissionEventRepository commissionEvents;

    public AdminFinanceOversightService(AgentCommissionRepository commissions, AgentPayoutRepository payouts,
            SellerSettlementRepository settlements, AgentWalletRepository wallet,
            AgentPayoutCommissionRepository payoutCommissions, AgentPayoutEventRepository payoutEvents,
            SellerSettlementEventRepository settlementEvents, AgentCommissionEventRepository commissionEvents) {
        this.commissions = commissions; this.payouts = payouts; this.settlements = settlements; this.wallet = wallet;
        this.payoutCommissions = payoutCommissions; this.payoutEvents = payoutEvents;
        this.settlementEvents = settlementEvents; this.commissionEvents = commissionEvents;
    }

    public Overview overview() {
        var cs = commissions.findAll(); var ps = payouts.findAll(); var ss = settlements.findAll();
        Instant stale = Instant.now().minus(Duration.ofHours(24));
        long stuck = ps.stream().filter(p -> p.getStatus()==AgentPayoutStatus.PROCESSING && p.getProcessingAt()!=null && p.getProcessingAt().isBefore(stale)).count()
                + ss.stream().filter(s -> s.getStatus()==SellerSettlementStatus.PROCESSING && s.getProcessingAt()!=null && s.getProcessingAt().isBefore(stale)).count();
        return new Overview(
                sumC(cs,"PENDING"), sumC(cs,"AVAILABLE"), sumC(cs,"PAID"), sumC(cs,"REVERSED"),
                sumP(ps,"REQUESTED"), sumP(ps,"PROCESSING"), sumP(ps,"PAID"), sumP(ps,"FAILED"),
                sumS(ss,"REQUESTED"), sumS(ss,"PROCESSING"), sumS(ss,"PAID"), sumS(ss,"FAILED"),
                ps.stream().filter(x->x.getStatus()==AgentPayoutStatus.FAILED).count(),
                ss.stream().filter(x->x.getStatus()==SellerSettlementStatus.FAILED).count(),
                cs.stream().filter(x->x.getStatus()==AgentCommissionStatus.REVERSED).count(), stuck);
    }

    public List<WalletRow> wallets() {
        Map<Long,List<AgentWalletEntry>> grouped = new LinkedHashMap<>();
        for (AgentWalletEntry e : wallet.findAll()) grouped.computeIfAbsent(e.getAgent().getId(), k->new ArrayList<>()).add(e);
        return grouped.values().stream().map(entries -> {
            AgentWalletEntry first=entries.get(0); Long agentId=first.getAgent().getId();
            BigDecimal available=entries.stream().map(AgentWalletEntry::getAmount).reduce(BigDecimal.ZERO,BigDecimal::add);
            BigDecimal pending=commissions.findByAgentIdOrderByCreatedAtDesc(agentId).stream().filter(c->c.getStatus()==AgentCommissionStatus.PENDING).map(AgentCommission::getAmount).reduce(BigDecimal.ZERO,BigDecimal::add);
            BigDecimal lifetime=entries.stream().filter(e->e.getEntryType()==AgentWalletEntryType.COMMISSION_AVAILABLE).map(AgentWalletEntry::getAmount).reduce(BigDecimal.ZERO,BigDecimal::add);
            BigDecimal paid=entries.stream().filter(e->e.getEntryType()==AgentWalletEntryType.PAYOUT).map(AgentWalletEntry::getAmount).reduce(BigDecimal.ZERO,BigDecimal::add).abs();
            Instant last=entries.stream().map(AgentWalletEntry::getOccurredAt).filter(Objects::nonNull).max(Instant::compareTo).orElse(null);
            return new WalletRow(agentId,first.getAgent().getAgentCode(),first.getAgent().getDisplayName(),available,pending,lifetime,paid,entries.size(),last);
        }).sorted(Comparator.comparing(WalletRow::lastActivityAt, Comparator.nullsLast(Comparator.reverseOrder()))).toList();
    }

    public PayoutDetail payout(Long id) {
        AgentPayout p=payouts.findById(id).orElseThrow(()->notFound("Payout"));
        return new PayoutDetail(p.getId(),p.getAgent().getId(),p.getAgent().getAgentCode(),p.getAgent().getDisplayName(),p.getAmount(),p.getCurrency(),p.getDestinationType(),p.getDestinationReference(),p.getStatus().name(),p.getProvider(),p.getProviderReference(),p.getFailureCode(),p.getFailureMessage(),p.getRequestedAt(),p.getProcessingAt(),p.getPaidAt(),p.getFailedAt(),p.getCancelledAt(),payoutCommissions.findByPayoutIdOrderByIdAsc(id).stream().map(x->x.getCommission().getId()).toList(),payoutEvents.findByPayoutIdOrderByOccurredAtAscIdAsc(id).stream().map(e->new EventRow(e.getId(),e.getEventType(),e.getNote(),e.getOccurredAt())).toList());
    }

    public SettlementDetail settlement(Long id) {
        SellerSettlement s=settlements.findById(id).orElseThrow(()->notFound("Settlement"));
        return new SettlementDetail(s.getId(),s.getSellerOrder().getId(),s.getSellerOrder().getOrder().getId(),s.getSeller().getId(),s.getSeller().getBusinessName(),s.getAmount(),s.getCurrency(),s.getDestinationType(),s.getDestinationReference(),s.getStatus().name(),s.getProvider(),s.getProviderReference(),s.getFailureCode(),s.getFailureMessage(),s.getRequestedAt(),s.getProcessingAt(),s.getPaidAt(),s.getFailedAt(),settlementEvents.findBySettlementIdOrderByOccurredAtAscIdAsc(id).stream().map(e->new EventRow(e.getId(),e.getEventType(),e.getNote(),e.getOccurredAt())).toList());
    }

    public CommissionDetail commission(Long id) {
        AgentCommission c=commissions.findById(id).orElseThrow(()->notFound("Commission"));
        return new CommissionDetail(c.getId(),c.getSellerOrder().getId(),c.getMarketplaceOrder().getId(),c.getAgent().getId(),c.getAgentCodeSnapshot(),c.getAgent().getDisplayName(),c.getReferralCodeSnapshot(),c.getAmount(),c.getCurrency(),c.getStatus().name(),c.getConfirmedAt(),c.getAvailableAt(),c.getPaidAt(),c.getCancelledAt(),c.getReversedAt(),c.getCreatedAt(),commissionEvents.findByCommissionIdOrderByOccurredAtAscIdAsc(id).stream().map(e->new EventRow(e.getId(),e.getEventType(),e.getNote(),e.getOccurredAt())).toList());
    }

    private BigDecimal sumC(List<AgentCommission> xs,String status){return xs.stream().filter(x->x.getStatus().name().equals(status)).map(AgentCommission::getAmount).reduce(BigDecimal.ZERO,BigDecimal::add);}
    private BigDecimal sumP(List<AgentPayout> xs,String status){return xs.stream().filter(x->x.getStatus().name().equals(status)).map(AgentPayout::getAmount).reduce(BigDecimal.ZERO,BigDecimal::add);}
    private BigDecimal sumS(List<SellerSettlement> xs,String status){return xs.stream().filter(x->x.getStatus().name().equals(status)).map(SellerSettlement::getAmount).reduce(BigDecimal.ZERO,BigDecimal::add);}
    private ResponseStatusException notFound(String what){return new ResponseStatusException(HttpStatus.NOT_FOUND,what+" not found");}
}
