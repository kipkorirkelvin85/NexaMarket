package com.example.backend.review;

import com.example.backend.review.dto.ReviewDtos.*;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/buyer/reviews/products/{productId}")
@PreAuthorize("hasRole('BUYER')")
public class BuyerReviewController {
    private final ReviewService service;
    public BuyerReviewController(ReviewService service) { this.service = service; }

    @GetMapping("/eligibility")
    public ReviewEligibilityResponse eligibility(@AuthenticationPrincipal Jwt jwt, @PathVariable Long productId) {
        return service.eligibility(jwt, productId);
    }

    @GetMapping("/mine")
    public BuyerReviewMineResponse mine(@AuthenticationPrincipal Jwt jwt, @PathVariable Long productId) {
        return service.mine(jwt, productId);
    }

    @PostMapping
    public ProductReviewResponse create(@AuthenticationPrincipal Jwt jwt, @PathVariable Long productId, @Valid @RequestBody ReviewRequest request) {
        return service.create(jwt, productId, request);
    }

    @PutMapping
    public ProductReviewResponse update(@AuthenticationPrincipal Jwt jwt, @PathVariable Long productId, @Valid @RequestBody ReviewRequest request) {
        return service.update(jwt, productId, request);
    }

    @DeleteMapping
    public ResponseEntity<Void> delete(@AuthenticationPrincipal Jwt jwt, @PathVariable Long productId) {
        service.delete(jwt, productId);
        return ResponseEntity.noContent().build();
    }
}
