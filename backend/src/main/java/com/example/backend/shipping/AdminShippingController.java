package com.example.backend.shipping;

import com.example.backend.catalog.common.FulfillmentType;
import com.example.backend.shipping.dto.*;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/shipping")
@PreAuthorize("hasRole('ADMIN')")
public class AdminShippingController {
    private final ShippingService service;
    public AdminShippingController(ShippingService service){this.service=service;}
    @GetMapping("/zones") public List<ShippingZoneResponse> zones(){return service.listZones();}
    @PutMapping("/zones/{zoneId}/rates/{fulfillmentType}") public ShippingZoneResponse updateRate(@PathVariable Long zoneId,@PathVariable FulfillmentType fulfillmentType,@Valid @RequestBody UpdateShippingRateRequest request){return service.updateRate(zoneId,fulfillmentType,request);}
}
