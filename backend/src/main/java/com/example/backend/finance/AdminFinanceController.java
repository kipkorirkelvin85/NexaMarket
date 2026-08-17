package com.example.backend.finance;
import com.example.backend.finance.dto.*;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/finance")
@PreAuthorize("hasRole('ADMIN')")
public class AdminFinanceController {
    private final PlatformFeeService service;
    public AdminFinanceController(PlatformFeeService service){this.service=service;}

    @GetMapping("/platform-fee") public PlatformFeeSettingResponse platformFee(){return service.getSetting();}
    @PutMapping("/platform-fee") public PlatformFeeSettingResponse updatePlatformFee(@Valid @RequestBody UpdatePlatformFeeRequest request){return service.updateSetting(request);}
    @GetMapping("/seller-orders") public List<SellerOrderFinancialResponse> sellerOrders(){return service.adminFinancials();}
    @GetMapping("/seller-orders/{sellerOrderId}") public SellerOrderFinancialResponse sellerOrder(@PathVariable Long sellerOrderId){return service.adminFinancial(sellerOrderId);}
}
