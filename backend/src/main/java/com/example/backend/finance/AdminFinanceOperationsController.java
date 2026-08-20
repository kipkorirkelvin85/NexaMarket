package com.example.backend.finance;

import com.example.backend.audit.AdminAuditService;
import com.example.backend.finance.commission.*;
import com.example.backend.finance.dto.FinanceOperationDtos.*;
import com.example.backend.finance.payout.*;
import com.example.backend.finance.settlement.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/finance")
@PreAuthorize("hasRole('ADMIN')")
public class AdminFinanceOperationsController {
    private final SellerSettlementService settlements;
    private final AgentPayoutService payouts;
    private final AgentCommissionRepository commissions;
    private final AdminAuditService audit;
    private final AdminFinanceOversightService oversight;

    public AdminFinanceOperationsController(
            SellerSettlementService settlements,
            AgentPayoutService payouts,
            AgentCommissionRepository commissions,
            AdminAuditService audit,
            AdminFinanceOversightService oversight
    ) {
        this.settlements=settlements;
        this.payouts=payouts;
        this.commissions=commissions;
        this.audit=audit;
        this.oversight=oversight;
    }

    @GetMapping("/overview")
    public com.example.backend.finance.dto.AdminFinanceOversightDtos.Overview overview(){ return oversight.overview(); }

    @GetMapping("/wallets")
    public List<com.example.backend.finance.dto.AdminFinanceOversightDtos.WalletRow> wallets(){ return oversight.wallets(); }

    @GetMapping("/payouts/{id}")
    public com.example.backend.finance.dto.AdminFinanceOversightDtos.PayoutDetail payoutDetail(@PathVariable Long id){ return oversight.payout(id); }

    @GetMapping("/settlements/{id}")
    public com.example.backend.finance.dto.AdminFinanceOversightDtos.SettlementDetail settlementDetail(@PathVariable Long id){ return oversight.settlement(id); }

    @GetMapping("/commissions/{id}")
    public com.example.backend.finance.dto.AdminFinanceOversightDtos.CommissionDetail commissionDetail(@PathVariable Long id){ return oversight.commission(id); }

    @GetMapping("/settlements")
    public List<SettlementResponse> settlements(){return settlements.adminAll().stream().map(this::settlement).toList();}

    @PostMapping("/seller-orders/{sellerOrderId}/settlement")
    public SettlementResponse createSettlement(
            @AuthenticationPrincipal Jwt jwt,
            HttpServletRequest http,
            @PathVariable Long sellerOrderId,
            @Valid @RequestBody DestinationRequest r
    ){
        SettlementResponse after = settlement(settlements.create(sellerOrderId,r.destinationType(),r.destinationReference()));
        audit.record(jwt,http,"SELLER_SETTLEMENT_CREATE","SELLER_SETTLEMENT",after.id(),null,after,
                AdminAuditService.metadata("sellerOrderId",sellerOrderId,"destinationType",r.destinationType()));
        return after;
    }

    @PostMapping("/settlements/{id}/process")
    public SettlementResponse processSettlement(@AuthenticationPrincipal Jwt jwt,HttpServletRequest http,@PathVariable Long id){
        SettlementResponse before = settlement(settlements.adminGet(id));
        SettlementResponse after = settlement(settlements.markProcessing(id));
        audit.record(jwt,http,"SELLER_SETTLEMENT_PROCESS","SELLER_SETTLEMENT",id,before,after,null);
        return after;
    }

    @PostMapping("/settlements/{id}/paid")
    public SettlementResponse paidSettlement(@AuthenticationPrincipal Jwt jwt,HttpServletRequest http,@PathVariable Long id,@RequestBody ProviderResultRequest r){
        SettlementResponse before = settlement(settlements.adminGet(id));
        SettlementResponse after = settlement(settlements.markPaid(id,r.provider(),r.providerReference()));
        audit.record(jwt,http,"SELLER_SETTLEMENT_PAID","SELLER_SETTLEMENT",id,before,after,
                AdminAuditService.metadata("provider",r.provider(),"providerReference",r.providerReference()));
        return after;
    }

    @PostMapping("/settlements/{id}/fail")
    public SettlementResponse failSettlement(@AuthenticationPrincipal Jwt jwt,HttpServletRequest http,@PathVariable Long id,@RequestBody ProviderResultRequest r){
        SettlementResponse before = settlement(settlements.adminGet(id));
        SettlementResponse after = settlement(settlements.markFailed(id,r.failureCode(),r.failureMessage()));
        audit.record(jwt,http,"SELLER_SETTLEMENT_FAIL","SELLER_SETTLEMENT",id,before,after,
                AdminAuditService.metadata("failureCode",r.failureCode()));
        return after;
    }

    @GetMapping("/payouts")
    public List<PayoutResponse> payouts(){return payouts.adminAll().stream().map(this::payout).toList();}

    @PostMapping("/payouts/{id}/process")
    public PayoutResponse processPayout(@AuthenticationPrincipal Jwt jwt,HttpServletRequest http,@PathVariable Long id){
        PayoutResponse before = payout(payouts.adminGet(id));
        PayoutResponse after = payout(payouts.markProcessing(id));
        audit.record(jwt,http,"AGENT_PAYOUT_PROCESS","AGENT_PAYOUT",id,before,after,null);
        return after;
    }

    @PostMapping("/payouts/{id}/paid")
    public PayoutResponse paidPayout(@AuthenticationPrincipal Jwt jwt,HttpServletRequest http,@PathVariable Long id,@RequestBody ProviderResultRequest r){
        PayoutResponse before = payout(payouts.adminGet(id));
        PayoutResponse after = payout(payouts.markPaid(id,r.provider(),r.providerReference()));
        audit.record(jwt,http,"AGENT_PAYOUT_PAID","AGENT_PAYOUT",id,before,after,
                AdminAuditService.metadata("provider",r.provider(),"providerReference",r.providerReference()));
        return after;
    }

    @PostMapping("/payouts/{id}/fail")
    public PayoutResponse failPayout(@AuthenticationPrincipal Jwt jwt,HttpServletRequest http,@PathVariable Long id,@RequestBody ProviderResultRequest r){
        PayoutResponse before = payout(payouts.adminGet(id));
        PayoutResponse after = payout(payouts.markFailed(id,r.failureCode(),r.failureMessage()));
        audit.record(jwt,http,"AGENT_PAYOUT_FAIL","AGENT_PAYOUT",id,before,after,
                AdminAuditService.metadata("failureCode",r.failureCode()));
        return after;
    }

    @GetMapping("/commissions")
    public List<CommissionResponse> commissions(){return commissions.findAllByOrderByCreatedAtDesc().stream().map(this::commission).toList();}

    private SettlementResponse settlement(SellerSettlement s){return new SettlementResponse(s.getId(),s.getSellerOrder().getId(),s.getSeller().getId(),s.getAmount(),s.getCurrency(),s.getDestinationType(),s.getDestinationReference(),s.getStatus().name(),s.getProvider(),s.getProviderReference(),s.getFailureCode(),s.getFailureMessage(),s.getRequestedAt(),s.getProcessingAt(),s.getPaidAt(),s.getFailedAt());}
    private PayoutResponse payout(AgentPayout p){return new PayoutResponse(p.getId(),p.getAmount(),p.getCurrency(),p.getDestinationType(),p.getDestinationReference(),p.getStatus().name(),p.getProvider(),p.getProviderReference(),p.getFailureCode(),p.getFailureMessage(),p.getRequestedAt(),p.getProcessingAt(),p.getPaidAt(),p.getFailedAt(),p.getCancelledAt());}
    private CommissionResponse commission(AgentCommission c){return new CommissionResponse(c.getId(),c.getSellerOrder().getId(),c.getMarketplaceOrder().getId(),c.getAgent().getId(),c.getAgentCodeSnapshot(),c.getReferralCodeSnapshot(),c.getAmount(),c.getCurrency(),c.getStatus().name(),c.getConfirmedAt(),c.getAvailableAt(),c.getPaidAt(),c.getCancelledAt(),c.getReversedAt(),c.getCreatedAt());}
}
