package com.example.backend.inquiry;

import com.example.backend.inquiry.dto.InquiryDetailResponse;
import com.example.backend.inquiry.dto.InquirySummaryResponse;
import com.example.backend.inquiry.dto.SendInquiryMessageRequest;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/seller/inquiries")
@PreAuthorize("hasRole('SELLER')")
public class SellerInquiryController {
    private final InquiryService service;

    public SellerInquiryController(InquiryService service) {
        this.service = service;
    }

    @GetMapping
    public List<InquirySummaryResponse> list(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) InquiryStatus status
    ) {
        return service.sellerList(jwt, status);
    }

    @GetMapping("/{inquiryId}")
    public InquiryDetailResponse detail(@AuthenticationPrincipal Jwt jwt, @PathVariable Long inquiryId) {
        return service.sellerDetail(jwt, inquiryId);
    }

    @PostMapping("/{inquiryId}/messages")
    public InquiryDetailResponse message(@AuthenticationPrincipal Jwt jwt, @PathVariable Long inquiryId, @Valid @RequestBody SendInquiryMessageRequest request) {
        return service.sellerMessage(jwt, inquiryId, request);
    }

    @PostMapping("/{inquiryId}/close")
    public InquiryDetailResponse close(@AuthenticationPrincipal Jwt jwt, @PathVariable Long inquiryId) {
        return service.sellerClose(jwt, inquiryId);
    }
}
