package com.example.backend.refund;

import com.example.backend.refund.dto.RefundDtos.*;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/buyer/refunds")
@PreAuthorize("hasRole('BUYER')")
public class BuyerRefundController {
    private final RefundService service;
    public BuyerRefundController(RefundService service){this.service=service;}

    @PostMapping("/orders/{orderId}")
    public RefundResponse create(@AuthenticationPrincipal Jwt jwt,@PathVariable Long orderId,@Valid @RequestBody CreateRefundRequest request){return service.create(jwt,orderId,request);}

    @GetMapping
    public List<RefundResponse> list(@AuthenticationPrincipal Jwt jwt){return service.buyerList(jwt);}

    @GetMapping("/{id}")
    public RefundResponse get(@AuthenticationPrincipal Jwt jwt,@PathVariable Long id){return service.buyerGet(jwt,id);}

    @PostMapping("/{id}/cancel")
    public RefundResponse cancel(@AuthenticationPrincipal Jwt jwt,@PathVariable Long id){return service.buyerCancel(jwt,id);}
}
