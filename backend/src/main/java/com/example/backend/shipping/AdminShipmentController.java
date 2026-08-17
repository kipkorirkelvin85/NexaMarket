package com.example.backend.shipping;

import com.example.backend.shipping.dto.DeliveryProofRequest;
import com.example.backend.shipping.dto.ShipmentResponse;
import com.example.backend.shipping.dto.ShipmentTransitionRequest;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/shipments")
@PreAuthorize("hasRole('ADMIN')")
public class AdminShipmentController {
    private final ShipmentService service;

    public AdminShipmentController(ShipmentService service) {
        this.service = service;
    }

    @GetMapping
    public List<ShipmentResponse> list() {
        return service.adminShipments();
    }

    @GetMapping("/{id}")
    public ShipmentResponse get(@PathVariable Long id) {
        return service.adminShipment(id);
    }

    @PostMapping("/{id}/transition")
    public ShipmentResponse transition(
            @PathVariable Long id,
            @Valid @RequestBody ShipmentTransitionRequest request
    ) {
        return service.adminTransition(id, request);
    }

    @PostMapping("/{id}/delivery-proof")
    public ShipmentResponse deliveryProof(
            @PathVariable Long id,
            @Valid @RequestBody DeliveryProofRequest request
    ) {
        return service.adminCaptureDeliveryProof(id, request);
    }
}
