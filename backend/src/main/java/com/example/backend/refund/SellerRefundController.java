package com.example.backend.refund;

import com.example.backend.refund.dto.RefundDtos.SellerRefundResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/seller/refunds")
@PreAuthorize("hasRole('SELLER')")
public class SellerRefundController {
    private final RefundService service;
    public SellerRefundController(RefundService service){this.service=service;}
    @GetMapping public List<SellerRefundResponse> list(@AuthenticationPrincipal Jwt jwt){return service.sellerList(jwt);}
}
