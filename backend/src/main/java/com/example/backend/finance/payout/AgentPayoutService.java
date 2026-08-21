package com.example.backend.finance.payout;

import com.example.backend.common.exception.ResourceNotFoundException;
import com.example.backend.finance.commission.*;
import com.example.backend.finance.wallet.*;
import com.example.backend.profile.ProfileStatus;
import com.example.backend.profile.VerificationStatus;
import com.example.backend.profile.agent.*;
import com.example.backend.notification.*;
import com.example.backend.trustsafety.RiskDetectionService;
import com.example.backend.settings.MarketplaceSettingsService;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Service
public class AgentPayoutService {
    private final AgentPayoutRepository payouts; private final AgentPayoutEventRepository events;
    private final AgentPayoutCommissionRepository allocations; private final AgentCommissionRepository commissions;
    private final AgentWalletRepository wallet; private final AgentProfileRepository agents; private final MarketplaceSettingsService marketplaceSettings;
    private final NotificationService notifications;
    private final RiskDetectionService riskDetection;

    public AgentPayoutService(AgentPayoutRepository payouts, AgentPayoutEventRepository events, AgentPayoutCommissionRepository allocations,
                              AgentCommissionRepository commissions, AgentWalletRepository wallet, AgentProfileRepository agents,
                              MarketplaceSettingsService marketplaceSettings, NotificationService notifications, RiskDetectionService riskDetection) {
        this.payouts=payouts;this.events=events;this.allocations=allocations;this.commissions=commissions;this.wallet=wallet;this.agents=agents;this.marketplaceSettings=marketplaceSettings;this.notifications=notifications;this.riskDetection=riskDetection;
    }

    @Transactional
    public AgentPayout request(Jwt jwt, BigDecimal amount, String destinationType, String destinationReference) {
        AgentProfile agent=currentAgent(jwt);
        if(amount==null||amount.compareTo(BigDecimal.ZERO)<=0) throw new IllegalArgumentException("Payout amount must be greater than 0 KES.");
        if(destinationType==null||destinationType.isBlank()||destinationReference==null||destinationReference.isBlank()) throw new IllegalArgumentException("Payout destination is required.");
        BigDecimal spendable=availableBalance(agent.getId()).subtract(reservedBalance(agent.getId()));
        if(amount.compareTo(spendable)>0) throw new IllegalStateException("Requested payout exceeds available balance.");
        AgentPayout p=new AgentPayout(); p.setAgent(agent); p.setAmount(amount); p.setCurrency("KES"); p.setDestinationType(destinationType.trim());
        p.setDestinationReference(destinationReference.trim()); p.setStatus(AgentPayoutStatus.REQUESTED); p.setRequestedAt(Instant.now());
        AgentPayout saved=payouts.saveAndFlush(p); allocate(saved); addEvent(saved,"PAYOUT_REQUESTED","Agent requested payout.");notifyAgent(saved,NotificationSeverity.WARNING,"Payout requested","Your KES "+amount.toPlainString()+" payout was requested."); return saved;
    }

    @Transactional public AgentPayout markProcessing(Long id){AgentPayout p=get(id);require(p,AgentPayoutStatus.REQUESTED,AgentPayoutStatus.FAILED);p.setStatus(AgentPayoutStatus.PROCESSING);p.setProcessingAt(Instant.now());addEvent(p,"PAYOUT_PROCESSING","Payout processing started.");notifyAgent(p,NotificationSeverity.WARNING,"Payout processing","Your payout is being processed.");return p;}
    @Transactional public AgentPayout markFailed(Long id,String code,String message){AgentPayout p=get(id);if(p.getStatus()==AgentPayoutStatus.PAID)throw new IllegalStateException("Paid payout cannot fail.");p.setStatus(AgentPayoutStatus.FAILED);p.setFailureCode(code);p.setFailureMessage(message);p.setFailedAt(Instant.now());addEvent(p,"PAYOUT_FAILED",message);notifyAgent(p,NotificationSeverity.ERROR,"Payout failed","Your payout could not be completed.");notifications.notifyActiveAdmins(NotificationType.PAYOUT,NotificationSeverity.ERROR,"Agent payout failed","Payout #"+p.getId()+" requires attention.","AGENT_PAYOUT",p.getId().toString(),"/admin/finance",null,"payout:"+p.getId()+":FAILED");riskDetection.payoutFailed(p);return p;}
    @Transactional public AgentPayout markPaid(Long id,String provider,String providerReference){AgentPayout p=get(id);require(p,AgentPayoutStatus.REQUESTED,AgentPayoutStatus.PROCESSING);p.setStatus(AgentPayoutStatus.PAID);p.setProvider(provider);p.setProviderReference(providerReference);p.setPaidAt(Instant.now());
        if(!wallet.existsByPayoutIdAndEntryType(p.getId(),AgentWalletEntryType.PAYOUT)){AgentWalletEntry e=new AgentWalletEntry();e.setAgent(p.getAgent());e.setPayout(p);e.setEntryType(AgentWalletEntryType.PAYOUT);e.setAmount(p.getAmount().negate());e.setCurrency(p.getCurrency());e.setReference(providerReference);e.setNote("Agent payout completed.");e.setOccurredAt(Instant.now());wallet.save(e);} 
        allocations.findByPayoutIdOrderByIdAsc(p.getId()).forEach(a->{AgentCommission c=a.getCommission();BigDecimal paidAllocated=allocations.findByCommissionId(c.getId()).stream().filter(x->x.getPayout().getStatus()==AgentPayoutStatus.PAID).map(AgentPayoutCommission::getAllocatedAmount).reduce(BigDecimal.ZERO,BigDecimal::add);if(paidAllocated.compareTo(c.getAmount())>=0&&c.getStatus()==AgentCommissionStatus.AVAILABLE){c.setStatus(AgentCommissionStatus.PAID);c.setPaidAt(Instant.now());}}); addEvent(p,"PAYOUT_PAID","Payout completed.");notifyAgent(p,NotificationSeverity.SUCCESS,"Payout paid","Your KES "+p.getAmount().toPlainString()+" payout has been paid.");return p;}

    @Transactional(readOnly=true) public List<AgentPayout> forAgent(Jwt jwt){return payouts.findByAgentIdOrderByCreatedAtDesc(currentAgent(jwt).getId());}
    @Transactional(readOnly=true) public List<AgentPayout> adminAll(){return payouts.findAllByOrderByCreatedAtDesc();}
    @Transactional(readOnly=true) public AgentPayout adminGet(Long id){return get(id);}
    public BigDecimal availableBalance(Long agentId){return wallet.findByAgentIdOrderByOccurredAtDescIdDesc(agentId).stream().map(AgentWalletEntry::getAmount).reduce(BigDecimal.ZERO,BigDecimal::add);}
    private BigDecimal reservedBalance(Long agentId){return payouts.findByAgentIdOrderByCreatedAtDesc(agentId).stream().filter(p->p.getStatus()==AgentPayoutStatus.REQUESTED||p.getStatus()==AgentPayoutStatus.PROCESSING).map(AgentPayout::getAmount).reduce(BigDecimal.ZERO,BigDecimal::add);}
    private void allocate(AgentPayout p) {
    BigDecimal remaining = p.getAmount();

    List<AgentCommission> available =
            commissions.findByAgentIdAndStatusOrderByAvailableAtAscIdAsc(
                    p.getAgent().getId(),
                    AgentCommissionStatus.AVAILABLE
            );

    // 1. Prefer a commission whose currently unallocated amount
    // exactly matches the remaining payout.
    while (remaining.signum() > 0) {

        AgentCommission exact = null;

        for (AgentCommission c : available) {
            BigDecimal unallocated = unallocatedAmount(c);

            if (unallocated.compareTo(remaining) == 0) {
                exact = c;
                break;
            }
        }

        if (exact == null) {
            break;
        }

        createAllocation(p, exact, remaining);
        remaining = BigDecimal.ZERO;
    }

    // 2. Then consume commissions that can be fully used without
    // partially consuming a larger commission.
    for (AgentCommission c : available) {
        if (remaining.signum() <= 0) {
            break;
        }

        BigDecimal unallocated = unallocatedAmount(c);

        if (unallocated.signum() <= 0) {
            continue;
        }

        if (unallocated.compareTo(remaining) <= 0) {
            createAllocation(p, c, unallocated);
            remaining = remaining.subtract(unallocated);
        }
    }

    // 3. Only if necessary, partially consume a larger commission.
    if (remaining.signum() > 0) {
        for (AgentCommission c : available) {
            if (remaining.signum() <= 0) {
                break;
            }

            BigDecimal unallocated = unallocatedAmount(c);

            if (unallocated.signum() <= 0) {
                continue;
            }

            BigDecimal used = unallocated.min(remaining);

            createAllocation(p, c, used);
            remaining = remaining.subtract(used);
        }
    }

    if (remaining.signum() > 0) {
        throw new IllegalStateException(
                "Unable to allocate payout to available commissions."
        );
    }
}

private BigDecimal unallocatedAmount(AgentCommission c) {
    BigDecimal allocated = allocations
            .findByCommissionId(c.getId())
            .stream()
            .filter(x ->
                    x.getPayout().getStatus() == AgentPayoutStatus.REQUESTED ||
                    x.getPayout().getStatus() == AgentPayoutStatus.PROCESSING ||
                    x.getPayout().getStatus() == AgentPayoutStatus.PAID
            )
            .map(AgentPayoutCommission::getAllocatedAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

    return c.getAmount().subtract(allocated);
}

private void createAllocation(
        AgentPayout payout,
        AgentCommission commission,
        BigDecimal amount
) {
    AgentPayoutCommission allocation = new AgentPayoutCommission();

    allocation.setPayout(payout);
    allocation.setCommission(commission);
    allocation.setAllocatedAmount(amount);

    allocations.save(allocation);
}
    private AgentPayout get(Long id){return payouts.findById(id).orElseThrow(()->new ResourceNotFoundException("Payout not found."));}
    private AgentProfile currentAgent(Jwt jwt){AgentProfile a=agents.findByUserId(Long.valueOf(jwt.getSubject())).orElseThrow(()->new ResourceNotFoundException("Agent profile not found."));if(a.getVerificationStatus()!=VerificationStatus.VERIFIED||a.getStatus()!=ProfileStatus.ACTIVE)throw new IllegalStateException("Agent account must be active and verified.");return a;}
    private void addEvent(AgentPayout p,String type,String note){AgentPayoutEvent e=new AgentPayoutEvent();e.setPayout(p);e.setEventType(type);e.setNote(note);e.setOccurredAt(Instant.now());events.save(e);}
    private void notifyAgent(AgentPayout p,NotificationSeverity severity,String title,String message){notifications.notifyUser(p.getAgent().getUser().getId(),NotificationType.PAYOUT,severity,title,message,"AGENT_PAYOUT",p.getId().toString(),"/agent/finance",null,"payout:"+p.getId()+":"+p.getStatus()+":agent");}
    private void require(AgentPayout p,AgentPayoutStatus...allowed){for(var s:allowed)if(p.getStatus()==s)return;throw new IllegalStateException("Invalid payout state transition from " + p.getStatus()+".");}
}
