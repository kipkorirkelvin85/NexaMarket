package com.example.backend.finance.engine;
import com.example.backend.finance.engine.dto.FinancialSnapshotResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/seller/orders")
@PreAuthorize("hasRole('SELLER')")
public class SellerFinancialEngineController {
 private final FinancialEngineService service;
 public SellerFinancialEngineController(FinancialEngineService service){this.service=service;}
 @GetMapping("/{sellerOrderId}/financial-snapshot")
 public FinancialSnapshotResponse snapshot(@AuthenticationPrincipal Jwt jwt,@PathVariable Long sellerOrderId){return service.sellerSnapshot(jwt,sellerOrderId);}
}
