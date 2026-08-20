package com.example.backend.finance.commission;

import com.example.backend.finance.engine.CollectionStatus;
import com.example.backend.finance.engine.FinancialSnapshot;
import com.example.backend.finance.wallet.AgentWalletEntry;
import com.example.backend.finance.wallet.AgentWalletEntryType;
import com.example.backend.finance.wallet.AgentWalletRepository;
import com.example.backend.order.SellerOrder;
import com.example.backend.notification.*;
import com.example.backend.trustsafety.RiskDetectionService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.Instant;

@Service
public class AgentCommissionService {
    private final AgentCommissionRepository commissions;
    private final AgentCommissionEventRepository events;
    private final AgentWalletRepository wallet;
    private final NotificationService notifications;
    private final RiskDetectionService riskDetection;

    public AgentCommissionService(AgentCommissionRepository commissions, AgentCommissionEventRepository events, AgentWalletRepository wallet, NotificationService notifications, RiskDetectionService riskDetection) {
        this.commissions = commissions; this.events = events; this.wallet = wallet; this.notifications = notifications; this.riskDetection = riskDetection;
    }

    @Transactional
    public void syncFromSnapshot(FinancialSnapshot snapshot) {
        SellerOrder so = snapshot.getSellerOrder();
        if (snapshot.getAgentCommission() == null || snapshot.getAgentCommission().compareTo(BigDecimal.ZERO) <= 0) return;
        if (so.getOrder().getReferralClick() == null) return;
        var link = so.getOrder().getReferralClick().getReferralLink();
        var agent = link.getPromotion().getAgent();
        AgentCommission c = commissions.findByAgentIdAndSellerOrderId(agent.getId(), so.getId()).orElseGet(() -> {
            AgentCommission n = new AgentCommission();
            n.setAgent(agent); n.setSellerOrder(so); n.setFinancialSnapshot(snapshot); n.setMarketplaceOrder(so.getOrder());
            n.setAgentCodeSnapshot(so.getOrder().getAgentCodeSnapshot());
            n.setReferralCodeSnapshot(so.getOrder().getReferralCodeSnapshot());
            n.setAmount(snapshot.getAgentCommission()); n.setCurrency("KES"); n.setStatus(AgentCommissionStatus.PENDING);
            AgentCommission saved = commissions.saveAndFlush(n);
            addEvent(saved, "COMMISSION_CREATED", "Commission entitlement created from snapshotted order attribution.");
            notifyAgent(saved, NotificationSeverity.INFO, "Attributed order recorded",
                    "Order " + saved.getMarketplaceOrder().getOrderNumber() + " was attributed to your promotion.", "CREATED", "/agent/performance");
            return saved;
        });
        if (snapshot.getCollectionStatus() == CollectionStatus.PAID && c.getStatus() == AgentCommissionStatus.PENDING) {
            c.setStatus(AgentCommissionStatus.CONFIRMED); c.setConfirmedAt(Instant.now());
            addEvent(c, "COMMISSION_CONFIRMED", "Buyer payment confirmed.");
        }
        if (snapshot.getCollectionStatus() == CollectionStatus.PAID && snapshot.getDeliveredAt() != null &&
                (c.getStatus() == AgentCommissionStatus.PENDING || c.getStatus() == AgentCommissionStatus.CONFIRMED)) {
            if (c.getConfirmedAt() == null) c.setConfirmedAt(Instant.now());
            c.setStatus(AgentCommissionStatus.AVAILABLE); c.setAvailableAt(Instant.now());
            addEvent(c, "COMMISSION_AVAILABLE", "Payment and delivery conditions satisfied.");
            notifyAgent(c, NotificationSeverity.SUCCESS, "Commission available",
                    "You have KES " + c.getAmount().toPlainString() + " available from an attributed sale.", "AVAILABLE", "/agent/finance");
            if (!wallet.existsByCommissionIdAndEntryType(c.getId(), AgentWalletEntryType.COMMISSION_AVAILABLE)) {
                AgentWalletEntry e = new AgentWalletEntry(); e.setAgent(agent); e.setCommission(c);
                e.setEntryType(AgentWalletEntryType.COMMISSION_AVAILABLE); e.setAmount(c.getAmount()); e.setCurrency(c.getCurrency());
                e.setReference("COMMISSION-" + c.getId()); e.setNote("Commission became available."); e.setOccurredAt(Instant.now());
                wallet.save(e);
            }
        }
    }

    @Transactional
    public void cancelForSnapshot(FinancialSnapshot snapshot, String reason) {
        commissions.findByFinancialSnapshotId(snapshot.getId()).ifPresent(c -> {
            if (c.getStatus() == AgentCommissionStatus.PAID || c.getStatus() == AgentCommissionStatus.REVERSED) return;
            if (c.getStatus() == AgentCommissionStatus.AVAILABLE && !wallet.existsByCommissionIdAndEntryType(c.getId(), AgentWalletEntryType.COMMISSION_REVERSAL)) {
                AgentWalletEntry e = new AgentWalletEntry(); e.setAgent(c.getAgent()); e.setCommission(c);
                e.setEntryType(AgentWalletEntryType.COMMISSION_REVERSAL); e.setAmount(c.getAmount().negate()); e.setCurrency(c.getCurrency());
                e.setReference("REVERSAL-" + c.getId()); e.setNote(reason); e.setOccurredAt(Instant.now()); wallet.save(e);
                c.setStatus(AgentCommissionStatus.REVERSED); c.setReversedAt(Instant.now()); addEvent(c, "COMMISSION_REVERSED", reason);
                notifyAgent(c, NotificationSeverity.WARNING, "Commission reversed", "A commission was reversed following an order adjustment.", "REVERSED", "/agent/finance");
                riskDetection.commissionReversed(c);
            } else {
                c.setStatus(AgentCommissionStatus.CANCELLED); c.setCancelledAt(Instant.now()); addEvent(c, "COMMISSION_CANCELLED", reason);
            }
        });
    }

    @Transactional
    public void reverseForRefund(FinancialSnapshot snapshot, String reason) {
        commissions.findByFinancialSnapshotId(snapshot.getId()).ifPresent(c -> {
            if (c.getStatus() == AgentCommissionStatus.REVERSED || c.getStatus() == AgentCommissionStatus.CANCELLED) return;
            if (c.getStatus() == AgentCommissionStatus.PENDING || c.getStatus() == AgentCommissionStatus.CONFIRMED) {
                c.setStatus(AgentCommissionStatus.CANCELLED);
                c.setCancelledAt(Instant.now());
                addEvent(c, "COMMISSION_CANCELLED", reason);
                return;
            }
            if (!wallet.existsByCommissionIdAndEntryType(c.getId(), AgentWalletEntryType.COMMISSION_REVERSAL)) {
                AgentWalletEntry e = new AgentWalletEntry();
                e.setAgent(c.getAgent());
                e.setCommission(c);
                e.setEntryType(AgentWalletEntryType.COMMISSION_REVERSAL);
                e.setAmount(c.getAmount().negate());
                e.setCurrency(c.getCurrency());
                e.setReference("REFUND-REVERSAL-" + c.getId());
                e.setNote(reason);
                e.setOccurredAt(Instant.now());
                wallet.save(e);
            }
            c.setStatus(AgentCommissionStatus.REVERSED);
            c.setReversedAt(Instant.now());
            addEvent(c, "COMMISSION_REVERSED_FOR_REFUND", reason);
            notifyAgent(c, NotificationSeverity.WARNING, "Commission reversed", "Commission for order " + c.getMarketplaceOrder().getOrderNumber() + " was reversed after a refund.", "REVERSED", "/agent/finance");
            riskDetection.commissionReversed(c);
        });
    }

    private void addEvent(AgentCommission c, String type, String note) {
        AgentCommissionEvent e = new AgentCommissionEvent(); e.setCommission(c); e.setEventType(type); e.setNote(note); e.setOccurredAt(Instant.now()); events.save(e);
    }

    private void notifyAgent(AgentCommission commission, NotificationSeverity severity, String title,
                             String message, String state, String actionUrl) {
        notifications.notifyUser(commission.getAgent().getUser().getId(), NotificationType.COMMISSION, severity,
                title, message, "AGENT_COMMISSION", commission.getId().toString(), actionUrl, null,
                "commission:" + commission.getId() + ":" + state + ":agent");
    }
}
