package com.example.backend.finance;
import com.example.backend.finance.dto.SellerOrderFinancialResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/seller/orders")
@PreAuthorize("hasRole('SELLER')")
public class SellerFinanceController {
    private final PlatformFeeService service;
    public SellerFinanceController(PlatformFeeService service){this.service=service;}
    @GetMapping("/{sellerOrderId}/financials")
    public SellerOrderFinancialResponse financials(@AuthenticationPrincipal Jwt jwt,@PathVariable Long sellerOrderId){
        return service.sellerFinancials(jwt,sellerOrderId);
    }
}
