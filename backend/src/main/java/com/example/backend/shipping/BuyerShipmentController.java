package com.example.backend.shipping;
import com.example.backend.shipping.dto.ShipmentResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController @RequestMapping("/api/v1/buyer/orders") @PreAuthorize("hasRole('BUYER')")
public class BuyerShipmentController{
 private final ShipmentService service; public BuyerShipmentController(ShipmentService service){this.service=service;}
 @GetMapping("/{orderId}/shipments") public List<ShipmentResponse> list(@AuthenticationPrincipal Jwt jwt,@PathVariable Long orderId){return service.buyerOrderShipments(jwt,orderId);}
}
