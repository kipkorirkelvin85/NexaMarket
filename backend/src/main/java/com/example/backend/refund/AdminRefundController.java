package com.example.backend.refund;

import com.example.backend.audit.AdminAuditService;
import com.example.backend.refund.dto.RefundDtos.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/refunds")
@PreAuthorize("hasRole('ADMIN')")
public class AdminRefundController {
    private final RefundService service;
    private final AdminAuditService audit;

    public AdminRefundController(RefundService service, AdminAuditService audit) {
        this.service = service;
        this.audit = audit;
    }

    @GetMapping public List<RefundResponse> list(){return service.adminList();}
    @GetMapping("/{id}") public RefundResponse get(@PathVariable Long id){return service.adminGet(id);}

    @PostMapping("/{id}/review")
    public RefundResponse review(@AuthenticationPrincipal Jwt jwt, HttpServletRequest http, @PathVariable Long id, @RequestBody ReviewRequest request){
        RefundResponse before = service.adminGet(id);
        RefundResponse after = service.review(id, request);
        audit.record(jwt,http,"REFUND_REVIEW","REFUND_REQUEST",id,before,after,AdminAuditService.metadata("orderId",after.orderId()));
        return after;
    }

    @PostMapping("/{id}/approve")
    public RefundResponse approve(@AuthenticationPrincipal Jwt jwt, HttpServletRequest http, @PathVariable Long id,@Valid @RequestBody ApproveRequest request){
        RefundResponse before = service.adminGet(id);
        RefundResponse after = service.approve(id, request);
        audit.record(jwt,http,"REFUND_APPROVE","REFUND_REQUEST",id,before,after,AdminAuditService.metadata("orderId",after.orderId(),"approvedAmount",after.approvedAmount()));
        return after;
    }

    @PostMapping("/{id}/reject")
    public RefundResponse reject(@AuthenticationPrincipal Jwt jwt, HttpServletRequest http, @PathVariable Long id,@Valid @RequestBody RejectRequest request){
        RefundResponse before = service.adminGet(id);
        RefundResponse after = service.reject(id, request);
        audit.record(jwt,http,"REFUND_REJECT","REFUND_REQUEST",id,before,after,AdminAuditService.metadata("orderId",after.orderId()));
        return after;
    }

    @PostMapping("/{id}/process")
    public RefundResponse process(@AuthenticationPrincipal Jwt jwt, HttpServletRequest http, @PathVariable Long id){
        RefundResponse before = service.adminGet(id);
        RefundResponse after = service.process(id);
        audit.record(jwt,http,"REFUND_PROCESS","REFUND_REQUEST",id,before,after,AdminAuditService.metadata("orderId",after.orderId()));
        return after;
    }

    @PostMapping("/{id}/complete")
    public RefundResponse complete(@AuthenticationPrincipal Jwt jwt, HttpServletRequest http, @PathVariable Long id,@Valid @RequestBody CompleteRequest request){
        RefundResponse before = service.adminGet(id);
        RefundResponse after = service.complete(id, request);
        audit.record(jwt,http,"REFUND_COMPLETE","REFUND_REQUEST",id,before,after,
                AdminAuditService.metadata("orderId",after.orderId(),"provider",after.provider(),"providerReference",after.providerReference()));
        return after;
    }
}
