package com.example.backend.finance;

import com.example.backend.audit.AdminAuditService;
import com.example.backend.finance.dto.*;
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
public class AdminFinanceController {
    private final PlatformFeeService service;
    private final AdminAuditService audit;

    public AdminFinanceController(PlatformFeeService service, AdminAuditService audit) {
        this.service=service;
        this.audit=audit;
    }

    @GetMapping("/platform-fee") public PlatformFeeSettingResponse platformFee(){return service.getSetting();}

    @PutMapping("/platform-fee")
    public PlatformFeeSettingResponse updatePlatformFee(@AuthenticationPrincipal Jwt jwt,HttpServletRequest http,@Valid @RequestBody UpdatePlatformFeeRequest request){
        PlatformFeeSettingResponse before = service.getSetting();
        PlatformFeeSettingResponse after = service.updateSetting(request);
        audit.record(jwt,http,"PLATFORM_FEE_UPDATE","PLATFORM_FEE_SETTING",1,before,after,null);
        return after;
    }

    @GetMapping("/seller-orders") public List<SellerOrderFinancialResponse> sellerOrders(){return service.adminFinancials();}
    @GetMapping("/seller-orders/{sellerOrderId}") public SellerOrderFinancialResponse sellerOrder(@PathVariable Long sellerOrderId){return service.adminFinancial(sellerOrderId);}
}
