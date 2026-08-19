package com.example.backend.shipping;

import com.example.backend.audit.AdminAuditService;
import com.example.backend.shipping.dto.DeliveryProofRequest;
import com.example.backend.shipping.dto.ShipmentResponse;
import com.example.backend.shipping.dto.ShipmentTransitionRequest;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/shipments")
@PreAuthorize("hasRole('ADMIN')")
public class AdminShipmentController {
    private final ShipmentService service;
    private final AdminAuditService audit;

    public AdminShipmentController(ShipmentService service, AdminAuditService audit) {
        this.service = service;
        this.audit = audit;
    }

    @GetMapping public List<ShipmentResponse> list(){return service.adminShipments();}
    @GetMapping("/{id}") public ShipmentResponse get(@PathVariable Long id){return service.adminShipment(id);}

    @PostMapping("/{id}/transition")
    public ShipmentResponse transition(@AuthenticationPrincipal Jwt jwt,HttpServletRequest http,@PathVariable Long id,@Valid @RequestBody ShipmentTransitionRequest request){
        ShipmentResponse before = service.adminShipment(id);
        ShipmentResponse after = service.adminTransition(id,request);
        audit.record(jwt,http,"SHIPMENT_TRANSITION","SHIPMENT",id,before,after,
                AdminAuditService.metadata("fromStatus",before.status(),"toStatus",after.status(),"sellerOrderId",after.sellerOrderId()));
        return after;
    }

    @PostMapping("/{id}/delivery-proof")
    public ShipmentResponse deliveryProof(@AuthenticationPrincipal Jwt jwt,HttpServletRequest http,@PathVariable Long id,@Valid @RequestBody DeliveryProofRequest request){
        ShipmentResponse before = service.adminShipment(id);
        ShipmentResponse after = service.adminCaptureDeliveryProof(id,request);
        audit.record(jwt,http,"SHIPMENT_DELIVERY_PROOF","SHIPMENT",id,before,after,
                AdminAuditService.metadata("sellerOrderId",after.sellerOrderId(),"orderId",after.orderId()));
        return after;
    }
}
