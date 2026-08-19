package com.example.backend.refund.dto;

import com.example.backend.refund.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class RefundDtos {
    private RefundDtos() {}

    public record EvidenceRequest(
            @Size(max = 40) String evidenceType,
            @Size(max = 1000) String referenceUrl,
            @Size(max = 500) String note
    ) {}

    public record CreateRefundRequest(
            @NotNull RefundRequestType type,
            @NotNull RefundReasonCode reasonCode,
            @Size(max = 1000) String reasonDetails,
            @NotNull @DecimalMin("0.01") BigDecimal requestedAmount,
            List<@Valid EvidenceRequest> evidence
    ) {}

    public record ReviewRequest(@Size(max = 1000) String adminNote) {}

    public record ApproveRequest(
            @NotNull @DecimalMin("0.01") BigDecimal approvedAmount,
            @Size(max = 1000) String adminNote
    ) {}

    public record RejectRequest(
            @NotBlank @Size(max = 1000) String adminNote
    ) {}

    public record CompleteRequest(
            @NotBlank @Size(max = 60) String provider,
            @NotBlank @Size(max = 160) String providerReference,
            @Size(max = 1000) String adminNote
    ) {}

    public record RefundEventResponse(Long id, String eventType, String note, Instant occurredAt) {}
    public record RefundEvidenceResponse(Long id, String evidenceType, String referenceUrl, String note, Instant createdAt) {}
    public record RefundAllocationResponse(Long id, Long sellerOrderId, Long financialSnapshotId, BigDecimal amount, String currency) {}

    public record RefundResponse(
            Long id,
            String requestNumber,
            Long orderId,
            String orderNumber,
            Long buyerUserId,
            RefundRequestType type,
            RefundRequestStatus status,
            RefundReasonCode reasonCode,
            String reasonDetails,
            BigDecimal requestedAmount,
            BigDecimal approvedAmount,
            String currency,
            String adminNote,
            String provider,
            String providerReference,
            Instant requestedAt,
            Instant reviewedAt,
            Instant approvedAt,
            Instant rejectedAt,
            Instant processingAt,
            Instant completedAt,
            Instant cancelledAt,
            List<RefundEvidenceResponse> evidence,
            List<RefundAllocationResponse> allocations,
            List<RefundEventResponse> events
    ) {}

    public record SellerRefundResponse(
            Long refundId,
            String requestNumber,
            Long orderId,
            String orderNumber,
            Long sellerOrderId,
            BigDecimal allocatedAmount,
            String currency,
            RefundRequestStatus status,
            RefundReasonCode reasonCode,
            Instant requestedAt,
            Instant completedAt
    ) {}
}
