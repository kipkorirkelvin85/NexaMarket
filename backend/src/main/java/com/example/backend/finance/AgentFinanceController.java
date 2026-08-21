package com.example.backend.finance;

import com.example.backend.finance.dto.FinanceOperationDtos.*;
import com.example.backend.finance.payout.*;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/agent")
@PreAuthorize("hasRole('AGENT')")
public class AgentFinanceController {
    private final AgentFinanceQueryService queries; private final AgentPayoutService payouts;
    public AgentFinanceController(AgentFinanceQueryService queries,AgentPayoutService payouts){this.queries=queries;this.payouts=payouts;}
    @GetMapping("/commissions") public List<AgentCommissionBreakdownResponse> commissions(@AuthenticationPrincipal Jwt jwt){return queries.commissions(jwt);}
    @GetMapping("/wallet") public WalletSummaryResponse wallet(@AuthenticationPrincipal Jwt jwt){return queries.summary(jwt);}
    @GetMapping("/wallet/entries") public List<WalletEntryResponse> entries(@AuthenticationPrincipal Jwt jwt){return queries.entries(jwt);}
    @GetMapping("/payouts") public List<PayoutResponse> payoutHistory(@AuthenticationPrincipal Jwt jwt){return payouts.forAgent(jwt).stream().map(this::payout).toList();}
    @PostMapping("/payouts") public PayoutResponse request(@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody PayoutRequest r){return payout(payouts.request(jwt,r.amount(),r.destinationType(),r.destinationReference()));}
    private PayoutResponse payout(AgentPayout p){return new PayoutResponse(p.getId(),p.getAmount(),p.getCurrency(),p.getDestinationType(),p.getDestinationReference(),p.getStatus().name(),p.getProvider(),p.getProviderReference(),p.getFailureCode(),p.getFailureMessage(),p.getRequestedAt(),p.getProcessingAt(),p.getPaidAt(),p.getFailedAt(),p.getCancelledAt());}
}
