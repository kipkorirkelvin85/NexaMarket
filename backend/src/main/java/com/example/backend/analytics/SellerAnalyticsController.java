package com.example.backend.analytics;

import com.example.backend.analytics.dto.AnalyticsDtos.SellerAnalytics;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/seller/analytics")
@PreAuthorize("hasRole('SELLER')")
public class SellerAnalyticsController {
    private final AnalyticsService service;
    public SellerAnalyticsController(AnalyticsService service) { this.service = service; }

    @GetMapping
    public SellerAnalytics analytics(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.seller(jwt, from, to);
    }
}
