package com.example.backend.shipping;

import com.example.backend.shipping.dto.ShipmentResponse;
import com.example.backend.shipping.dto.ShipmentTransitionRequest;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/seller/orders")
@PreAuthorize("hasRole('SELLER')")
public class SellerShipmentController {
    private final ShipmentService service;

    public SellerShipmentController(ShipmentService service) {
        this.service = service;
    }

    @GetMapping("/{sellerOrderId}/shipment")
    public ShipmentResponse get(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long sellerOrderId
    ) {
        return service.sellerOrderShipment(jwt, sellerOrderId);
    }

    @PostMapping("/{sellerOrderId}/shipment/ready-for-pickup")
    public ShipmentResponse readyForPickup(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long sellerOrderId,
            @Valid @RequestBody ShipmentTransitionRequest request
    ) {
        return service.sellerTransition(jwt, sellerOrderId, request);
    }
}
