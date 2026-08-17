package com.example.backend.shipping;

import com.example.backend.catalog.common.FulfillmentType;
import com.example.backend.shipping.dto.*;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/seller/shipping")
@PreAuthorize("hasRole('SELLER')")
public class SellerShippingController {
    private final ShippingService service;
    public SellerShippingController(ShippingService service) { this.service = service; }

    @GetMapping("/zones")
    public List<SellerShippingZoneResponse> zones(@AuthenticationPrincipal Jwt jwt) { return service.listSellerZones(jwt); }

    @PutMapping("/zones/{zoneId}/rates/{fulfillmentType}")
    public SellerShippingZoneResponse updateRate(@AuthenticationPrincipal Jwt jwt,
                                                  @PathVariable Long zoneId,
                                                  @PathVariable FulfillmentType fulfillmentType,
                                                  @Valid @RequestBody UpdateShippingRateRequest request) {
        return service.updateSellerRate(jwt, zoneId, fulfillmentType, request);
    }
}
