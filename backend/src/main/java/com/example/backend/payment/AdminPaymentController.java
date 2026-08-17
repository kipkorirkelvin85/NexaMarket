package com.example.backend.payment;

import com.example.backend.payment.dto.*;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/payments")
@PreAuthorize("hasRole('ADMIN')")
public class AdminPaymentController {
    private final PaymentService service;

    public AdminPaymentController(PaymentService service) {
        this.service = service;
    }

    @GetMapping
    public List<PaymentResponse> list() {
        return service.adminPayments();
    }

    @GetMapping("/{paymentId}")
    public PaymentResponse get(@PathVariable Long paymentId) {
        return service.adminPayment(paymentId);
    }

    @PostMapping("/{paymentId}/manual-confirm")
    public PaymentResponse manualConfirm(
            @PathVariable Long paymentId,
            @Valid @RequestBody ManualConfirmPaymentRequest request
    ) {
        return service.manualConfirm(paymentId, request);
    }

    @PostMapping("/{paymentId}/manual-fail")
    public PaymentResponse manualFail(
            @PathVariable Long paymentId,
            @Valid @RequestBody ManualFailPaymentRequest request
    ) {
        return service.manualFail(paymentId, request);
    }
}
