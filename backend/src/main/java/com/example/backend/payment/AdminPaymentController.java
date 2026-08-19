package com.example.backend.payment;

import com.example.backend.audit.AdminAuditService;
import com.example.backend.payment.dto.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/payments")
@PreAuthorize("hasRole('ADMIN')")
public class AdminPaymentController {
    private final PaymentService service;
    private final AdminAuditService audit;

    public AdminPaymentController(PaymentService service, AdminAuditService audit) {
        this.service = service;
        this.audit = audit;
    }

    @GetMapping public List<PaymentResponse> list(){return service.adminPayments();}
    @GetMapping("/{paymentId}") public PaymentResponse get(@PathVariable Long paymentId){return service.adminPayment(paymentId);}

    @PostMapping("/{paymentId}/manual-confirm")
    public PaymentResponse manualConfirm(@AuthenticationPrincipal Jwt jwt, HttpServletRequest http, @PathVariable Long paymentId,@Valid @RequestBody ManualConfirmPaymentRequest request){
        PaymentResponse before = service.adminPayment(paymentId);
        PaymentResponse after = service.manualConfirm(paymentId, request);
        audit.record(jwt,http,"PAYMENT_MANUAL_CONFIRM","PAYMENT",paymentId,before,after,AdminAuditService.metadata("orderId",after.orderId()));
        return after;
    }

    @PostMapping("/{paymentId}/manual-fail")
    public PaymentResponse manualFail(@AuthenticationPrincipal Jwt jwt, HttpServletRequest http, @PathVariable Long paymentId,@Valid @RequestBody ManualFailPaymentRequest request){
        PaymentResponse before = service.adminPayment(paymentId);
        PaymentResponse after = service.manualFail(paymentId, request);
        audit.record(jwt,http,"PAYMENT_MANUAL_FAIL","PAYMENT",paymentId,before,after,AdminAuditService.metadata("orderId",after.orderId()));
        return after;
    }
}
