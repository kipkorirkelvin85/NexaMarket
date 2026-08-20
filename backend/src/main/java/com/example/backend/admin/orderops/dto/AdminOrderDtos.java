package com.example.backend.admin.orderops.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class AdminOrderDtos {
    private AdminOrderDtos() {}

    public record SummaryResponse(long totalOrders, long paidOrders, long inFulfilmentOrders, long exceptionOrders) {}

    public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {}

    public record OrderListItem(
            Long id, String orderNumber, Long buyerUserId, String buyerName, String buyerEmail,
            BigDecimal totalAmount, String status, String paymentStatus, String fulfilmentStatus,
            String refundStatus, int sellerCount, boolean attributed, int exceptionCount, Instant createdAt
    ) {}

    public record BuyerSummary(Long userId, String name, String email, String phoneNumber, String status, long orderCount) {}

    public record OrderItemSummary(
            Long id, Long productId, Long variantId, String productName, String sku, String sellerName,
            int quantity, BigDecimal unitPrice, BigDecimal lineSubtotal, BigDecimal agentCommissionSnapshot,
            BigDecimal platformFeeSnapshot, BigDecimal sellerAmountSnapshot, boolean attributed
    ) {}

    public record ShipmentEventSummary(Long id, String status, String eventType, String note, Instant occurredAt) {}

    public record ShipmentSummary(
            Long id, String status, String fulfillmentType, String shippingZoneCode, String shippingZoneName,
            BigDecimal shippingAmount, Instant createdAt, Instant updatedAt, List<ShipmentEventSummary> events
    ) {}

    public record FinancialSummary(
            Long id, BigDecimal productSubtotal, BigDecimal shippingFee, BigDecimal buyerTotal,
            BigDecimal agentCommission, BigDecimal platformFee, BigDecimal sellerProductAmount,
            BigDecimal processingFee, BigDecimal refundAmount, BigDecimal netCollected,
            String collectionStatus, String settlementStatus, Instant paidAt, Instant deliveredAt,
            Instant eligibleAt, Instant settledAt
    ) {}

    public record SellerOrderSummary(
            Long id, Long sellerId, String sellerName, String sellerVerificationStatus, String sellerStatus,
            String fulfillmentType, BigDecimal itemSubtotal, BigDecimal shippingAmount, BigDecimal totalAmount,
            String status, List<OrderItemSummary> items, ShipmentSummary shipment, FinancialSummary finance
    ) {}

    public record PaymentAttemptSummary(
            Long id, int attemptNumber, String provider, String method, String status, String providerReference,
            String failureCode, String failureMessage, Instant initiatedAt, Instant completedAt
    ) {}

    public record PaymentSummary(
            Long id, String paymentReference, String method, String provider, String status, BigDecimal amount,
            String currency, Instant paidAt, Instant createdAt, List<PaymentAttemptSummary> attempts
    ) {}

    public record RefundSummary(
            Long id, String requestNumber, String status, String reasonCode, String reasonDetails,
            BigDecimal requestedAmount, BigDecimal approvedAmount, String currency,
            Instant requestedAt, Instant completedAt
    ) {}

    public record CommissionSummary(
            Long id, Long agentId, String agentCode, String agentName, Long sellerOrderId,
            BigDecimal amount, String currency, String status, Instant createdAt
    ) {}

    public record RiskCaseSummary(Long id, String caseNumber, String status, String severity, String domain, String summary) {}

    public record SupportNoteResponse(Long id, Long orderId, Long adminUserId, String adminName, String adminEmail, String note, Instant createdAt) {}

    public record CreateSupportNoteRequest(@NotBlank @Size(min = 3, max = 2000) String note) {}

    public record TimelineEvent(
            Instant occurredAt, String type, String title, String description, String severity,
            String entityType, String entityId, String actionUrl
    ) {}

    public record OrderDetailResponse(
            Long id, String orderNumber, String status, BigDecimal subtotal, BigDecimal shippingAmount,
            BigDecimal totalAmount, String recipientName, String phoneNumber, String country, String city,
            String area, String addressLine1, String addressLine2, String deliveryInstructions,
            Instant paymentDueAt, Instant createdAt, Instant updatedAt,
            BuyerSummary buyer, List<SellerOrderSummary> sellerOrders, PaymentSummary payment,
            List<RefundSummary> refunds, List<CommissionSummary> commissions, List<RiskCaseSummary> riskCases,
            List<SupportNoteResponse> supportNotes, List<TimelineEvent> timeline, List<String> operationalExceptions,
            String agentCodeSnapshot, String referralCodeSnapshot, Long attributedProductId
    ) {}
}
