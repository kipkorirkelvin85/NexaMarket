package com.example.backend.checkout;
import com.example.backend.checkout.dto.*;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/v1/buyer/checkout") @PreAuthorize("hasRole('BUYER')")
public class CheckoutController {
 private final CheckoutService service; public CheckoutController(CheckoutService service){this.service=service;}
 @PostMapping("/sessions") public CheckoutSessionResponse create(@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody CreateCheckoutRequest request){return service.create(jwt,request);}
 @GetMapping("/sessions/{id}") public CheckoutSessionResponse get(@AuthenticationPrincipal Jwt jwt,@PathVariable Long id){return service.get(jwt,id);}
 @PostMapping("/sessions/{id}/cancel") public CheckoutSessionResponse cancel(@AuthenticationPrincipal Jwt jwt,@PathVariable Long id){return service.cancel(jwt,id);}
}
