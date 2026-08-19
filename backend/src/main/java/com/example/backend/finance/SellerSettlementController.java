package com.example.backend.finance;

import com.example.backend.finance.dto.FinanceOperationDtos.SettlementResponse;
import com.example.backend.finance.settlement.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/seller")
@PreAuthorize("hasRole('SELLER')")
public class SellerSettlementController {
    private final SellerSettlementService service;
    public SellerSettlementController(SellerSettlementService service){this.service=service;}
    @GetMapping("/settlements") public List<SettlementResponse> list(@AuthenticationPrincipal Jwt jwt){return service.sellerHistory(jwt).stream().map(this::response).toList();}
    private SettlementResponse response(SellerSettlement s){return new SettlementResponse(s.getId(),s.getSellerOrder().getId(),s.getSeller().getId(),s.getAmount(),s.getCurrency(),s.getDestinationType(),s.getDestinationReference(),s.getStatus().name(),s.getProvider(),s.getProviderReference(),s.getFailureCode(),s.getFailureMessage(),s.getRequestedAt(),s.getProcessingAt(),s.getPaidAt(),s.getFailedAt());}
}
