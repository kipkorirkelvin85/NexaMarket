package com.example.backend.order;
import com.example.backend.order.dto.*;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController @RequestMapping("/api/v1/buyer/orders") @PreAuthorize("hasRole('BUYER')")
public class BuyerOrderController {
    private final OrderService service; public BuyerOrderController(OrderService service){this.service=service;}
    @PostMapping public BuyerOrderResponse create(@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody CreateOrderRequest request){return service.create(jwt,request);}
    @GetMapping public List<BuyerOrderListItemResponse> list(@AuthenticationPrincipal Jwt jwt){return service.buyerOrders(jwt);}
    @GetMapping("/{id}") public BuyerOrderResponse get(@AuthenticationPrincipal Jwt jwt,@PathVariable Long id){return service.buyerOrder(jwt,id);}
    @PostMapping("/{id}/cancel") public BuyerOrderResponse cancel(@AuthenticationPrincipal Jwt jwt,@PathVariable Long id){return service.cancelBuyerOrder(jwt,id);}
}
