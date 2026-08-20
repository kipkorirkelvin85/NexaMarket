package com.example.backend.wishlist;

import com.example.backend.wishlist.dto.WishlistDtos.WishlistItemResponse;
import com.example.backend.wishlist.dto.WishlistDtos.WishlistStatusResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/buyer/wishlist")
@PreAuthorize("hasRole('BUYER')")
public class BuyerWishlistController {
    private final WishlistService service;
    public BuyerWishlistController(WishlistService service) { this.service = service; }

    @GetMapping
    public List<WishlistItemResponse> list(@AuthenticationPrincipal Jwt jwt) { return service.list(jwt); }

    @PostMapping("/products/{productId}")
    public WishlistItemResponse save(@AuthenticationPrincipal Jwt jwt, @PathVariable Long productId) { return service.save(jwt, productId); }

    @DeleteMapping("/products/{productId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@AuthenticationPrincipal Jwt jwt, @PathVariable Long productId) { service.remove(jwt, productId); }

    @GetMapping("/products/{productId}/status")
    public WishlistStatusResponse status(@AuthenticationPrincipal Jwt jwt, @PathVariable Long productId) { return service.status(jwt, productId); }
}
