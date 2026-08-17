package com.example.backend.order;
import com.example.backend.order.dto.SellerOrderResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController @RequestMapping("/api/v1/seller/orders") @PreAuthorize("hasRole('SELLER')")
public class SellerOrderController {
    private final OrderService service; public SellerOrderController(OrderService service){this.service=service;}
    @GetMapping public List<SellerOrderResponse> list(@AuthenticationPrincipal Jwt jwt){return service.sellerOrders(jwt);}
    @GetMapping("/{id}") public SellerOrderResponse get(@AuthenticationPrincipal Jwt jwt,@PathVariable Long id){return service.sellerOrder(jwt,id);}
}
