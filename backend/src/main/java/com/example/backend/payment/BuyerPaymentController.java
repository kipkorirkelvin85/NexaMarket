package com.example.backend.payment;

import com.example.backend.payment.dto.*;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/buyer")
@PreAuthorize("hasRole('BUYER')")
public class BuyerPaymentController {
    private final PaymentService service;

    public BuyerPaymentController(PaymentService service) {
        this.service = service;
    }

    @PostMapping("/orders/{orderId}/payment")
    public PaymentResponse createOrRetry(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long orderId,
            @Valid @RequestBody CreatePaymentRequest request
    ) {
        return service.createOrRetry(jwt, orderId, request);
    }

    @GetMapping("/payments/{paymentId}")
    public PaymentResponse payment(@AuthenticationPrincipal Jwt jwt, @PathVariable Long paymentId) {
        return service.buyerPayment(jwt, paymentId);
    }

    @GetMapping("/orders/{orderId}/payment")
    public PaymentResponse orderPayment(@AuthenticationPrincipal Jwt jwt, @PathVariable Long orderId) {
        return service.buyerOrderPayment(jwt, orderId);
    }
}
