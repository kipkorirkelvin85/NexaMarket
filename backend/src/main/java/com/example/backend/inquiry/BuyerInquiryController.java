package com.example.backend.inquiry;

import com.example.backend.inquiry.dto.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/buyer/inquiries")
@PreAuthorize("hasRole('BUYER')")
public class BuyerInquiryController {
    private final InquiryService service;

    public BuyerInquiryController(InquiryService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public InquiryDetailResponse create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateInquiryRequest request) {
        return service.create(jwt, request);
    }

    @GetMapping
    public List<InquirySummaryResponse> list(@AuthenticationPrincipal Jwt jwt) {
        return service.buyerList(jwt);
    }

    @GetMapping("/{inquiryId}")
    public InquiryDetailResponse detail(@AuthenticationPrincipal Jwt jwt, @PathVariable Long inquiryId) {
        return service.buyerDetail(jwt, inquiryId);
    }

    @PostMapping("/{inquiryId}/messages")
    public InquiryDetailResponse message(@AuthenticationPrincipal Jwt jwt, @PathVariable Long inquiryId, @Valid @RequestBody SendInquiryMessageRequest request) {
        return service.buyerMessage(jwt, inquiryId, request);
    }

    @PostMapping("/{inquiryId}/close")
    public InquiryDetailResponse close(@AuthenticationPrincipal Jwt jwt, @PathVariable Long inquiryId) {
        return service.buyerClose(jwt, inquiryId);
    }
}
