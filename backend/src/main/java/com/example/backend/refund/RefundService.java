package com.example.backend.refund;

import com.example.backend.common.exception.ResourceNotFoundException;
import com.example.backend.finance.engine.FinancialEngineService;
import com.example.backend.finance.engine.FinancialSnapshot;
import com.example.backend.finance.engine.FinancialSnapshotRepository;
import com.example.backend.finance.settlement.SellerSettlementEvent;
import com.example.backend.finance.settlement.SellerSettlementStatus;
import com.example.backend.order.*;
import com.example.backend.payment.*;
import com.example.backend.profile.ProfileStatus;
import com.example.backend.profile.VerificationStatus;
import com.example.backend.profile.seller.SellerProfile;
import com.example.backend.profile.seller.SellerProfileRepository;
import com.example.backend.refund.dto.RefundDtos.*;
import com.example.backend.user.User;
import com.example.backend.user.UserRepository;
import com.example.backend.notification.NotificationService;
import com.example.backend.notification.NotificationSeverity;
import com.example.backend.notification.NotificationType;
import com.example.backend.trustsafety.RiskDetectionService;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class RefundService {
    private static final List<RefundRequestStatus> ACTIVE = List.of(
            RefundRequestStatus.REQUESTED,
            RefundRequestStatus.UNDER_REVIEW,
            RefundRequestStatus.APPROVED,
            RefundRequestStatus.PROCESSING
    );

    private final RefundRequestRepository refunds;
    private final RefundEventRepository events;
    private final RefundEvidenceRepository evidence;
    private final RefundSellerAllocationRepository allocations;
    private final RefundMarketplaceOrderRepository orders;
    private final RefundSellerOrderRepository sellerOrders;
    private final RefundPaymentRepository payments;
    private final RefundSellerSettlementRepository settlements;
    private final RefundSellerSettlementEventRepository settlementEvents;
    private final FinancialSnapshotRepository snapshots;
    private final FinancialEngineService financialEngine;
    private final UserRepository users;
    private final SellerProfileRepository sellers;
    private final NotificationService notificationService;
    private final RiskDetectionService riskDetectionService;

    public RefundService(
            RefundRequestRepository refunds,
            RefundEventRepository events,
            RefundEvidenceRepository evidence,
            RefundSellerAllocationRepository allocations,
            RefundMarketplaceOrderRepository orders,
            RefundSellerOrderRepository sellerOrders,
            RefundPaymentRepository payments,
            RefundSellerSettlementRepository settlements,
            RefundSellerSettlementEventRepository settlementEvents,
            FinancialSnapshotRepository snapshots,
            FinancialEngineService financialEngine,
            UserRepository users,
            SellerProfileRepository sellers,
            NotificationService notificationService,
            RiskDetectionService riskDetectionService
    ) {
        this.refunds = refunds;
        this.events = events;
        this.evidence = evidence;
        this.allocations = allocations;
        this.orders = orders;
        this.sellerOrders = sellerOrders;
        this.payments = payments;
        this.settlements = settlements;
        this.settlementEvents = settlementEvents;
        this.snapshots = snapshots;
        this.financialEngine = financialEngine;
        this.users = users;
        this.sellers = sellers;
        this.notificationService = notificationService;
        this.riskDetectionService = riskDetectionService;
    }

    @Transactional
    public RefundResponse create(Jwt jwt, Long orderId, CreateRefundRequest request) {
        User buyer = currentBuyer(jwt);
        MarketplaceOrder order = orders.findByIdAndBuyerId(orderId, buyer.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Order not found."));
        Payment payment = payments.findByOrderId(order.getId())
                .orElseThrow(() -> new IllegalStateException("A refund can only be requested for an order with a payment record."));
        if (payment.getStatus() != PaymentStatus.PAID && payment.getStatus() != PaymentStatus.PARTIALLY_REFUNDED) {
            throw new IllegalStateException("Only paid orders are eligible for refund requests.");
        }
        if (refunds.existsByOrderIdAndStatusIn(order.getId(), ACTIVE)) {
            throw new IllegalStateException("This order already has an active refund or dispute request.");
        }
        BigDecimal completed = completedRefundTotal(order.getId());
        BigDecimal remaining = payment.getAmount().subtract(completed);
        if (request.requestedAmount().compareTo(remaining) > 0) {
            throw new IllegalArgumentException("Requested refund exceeds the remaining refundable amount of " + remaining + " KES.");
        }

        RefundRequest r = new RefundRequest();
        r.setOrder(order);
        r.setBuyer(buyer);
        r.setRequestNumber(newRequestNumber());
        r.setType(request.type());
        r.setReasonCode(request.reasonCode());
        r.setReasonDetails(clean(request.reasonDetails()));
        r.setRequestedAmount(request.requestedAmount().setScale(2, RoundingMode.HALF_UP));
        r.setCurrency(payment.getCurrency());
        r.setStatus(RefundRequestStatus.REQUESTED);
        r.setRequestedAt(Instant.now());
        RefundRequest saved = refunds.saveAndFlush(r);
        addEvent(saved, "REFUND_REQUESTED", "Buyer submitted a " + saved.getType().name().toLowerCase(Locale.ROOT) + " request.");
        if (request.evidence() != null) {
            for (EvidenceRequest item : request.evidence()) addEvidence(saved, item);
        }
        notifyRefund(saved, RefundRequestStatus.REQUESTED, NotificationSeverity.WARNING, "Refund request submitted",
                "Refund " + saved.getRequestNumber() + " was submitted and is awaiting review.");
        for (SellerOrder sellerOrder : sellerOrders.findByOrderIdOrderByIdAsc(order.getId())) {
            notificationService.notifyUser(sellerOrder.getSeller().getUser().getId(), NotificationType.REFUND, NotificationSeverity.WARNING,
                    "Refund requested", "Refund " + saved.getRequestNumber() + " was requested for order " + order.getOrderNumber() + ".",
                    "REFUND_REQUEST", saved.getId().toString(), "/seller/refunds", null,
                    "refund:" + saved.getId() + ":REQUESTED:seller:" + sellerOrder.getSeller().getId());
        }
        notificationService.notifyActiveAdmins(NotificationType.REFUND, NotificationSeverity.WARNING,
                "Refund awaiting review", "Refund " + saved.getRequestNumber() + " requires review.",
                "REFUND_REQUEST", saved.getId().toString(), "/admin/refunds/" + saved.getId(), null,
                "refund:" + saved.getId() + ":REQUESTED");
        riskDetectionService.refundRequested(saved);
        return response(saved);
    }

    @Transactional(readOnly = true)
    public List<RefundResponse> buyerList(Jwt jwt) {
        User buyer = currentBuyer(jwt);
        return refunds.findByBuyerIdOrderByCreatedAtDesc(buyer.getId()).stream().map(this::response).toList();
    }

    @Transactional(readOnly = true)
    public RefundResponse buyerGet(Jwt jwt, Long id) {
        User buyer = currentBuyer(jwt);
        return response(refunds.findByIdAndBuyerId(id, buyer.getId()).orElseThrow(() -> new ResourceNotFoundException("Refund request not found.")));
    }

    @Transactional
    public RefundResponse buyerCancel(Jwt jwt, Long id) {
        User buyer = currentBuyer(jwt);
        RefundRequest r = refunds.findByIdAndBuyerId(id, buyer.getId()).orElseThrow(() -> new ResourceNotFoundException("Refund request not found."));
        if (r.getStatus() != RefundRequestStatus.REQUESTED) throw new IllegalStateException("Only a newly requested refund can be cancelled by the buyer.");
        r.setStatus(RefundRequestStatus.CANCELLED);
        r.setCancelledAt(Instant.now());
        addEvent(r, "REFUND_CANCELLED", "Buyer cancelled the request.");
        return response(r);
    }

    @Transactional(readOnly = true)
    public List<RefundResponse> adminList() {
        return refunds.findAllByOrderByCreatedAtDesc().stream().map(this::response).toList();
    }

    @Transactional(readOnly = true)
    public RefundResponse adminGet(Long id) { return response(get(id)); }

    @Transactional
    public RefundResponse review(Long id, ReviewRequest request) {
        RefundRequest r = get(id);
        require(r, RefundRequestStatus.REQUESTED);
        r.setStatus(RefundRequestStatus.UNDER_REVIEW);
        r.setReviewedAt(Instant.now());
        r.setAdminNote(clean(request.adminNote()));
        addEvent(r, "REFUND_UNDER_REVIEW", r.getAdminNote());
        notifyRefund(r, RefundRequestStatus.UNDER_REVIEW, NotificationSeverity.INFO, "Refund under review",
                "Refund " + r.getRequestNumber() + " is now under review.");
        return response(r);
    }

    @Transactional
    public RefundResponse approve(Long id, ApproveRequest request) {
        RefundRequest r = get(id);
        require(r, RefundRequestStatus.REQUESTED, RefundRequestStatus.UNDER_REVIEW);
        BigDecimal approved = request.approvedAmount().setScale(2, RoundingMode.HALF_UP);
        if (approved.compareTo(r.getRequestedAmount()) > 0) throw new IllegalArgumentException("Approved amount cannot exceed requested amount.");
        BigDecimal remaining = payments.findByOrderId(r.getOrder().getId()).orElseThrow(() -> new ResourceNotFoundException("Payment not found."))
                .getAmount().subtract(completedRefundTotal(r.getOrder().getId()));
        if (approved.compareTo(remaining) > 0) throw new IllegalArgumentException("Approved amount exceeds remaining refundable payment amount.");
        r.setApprovedAmount(approved);
        r.setAdminNote(clean(request.adminNote()));
        r.setStatus(RefundRequestStatus.APPROVED);
        r.setReviewedAt(r.getReviewedAt() == null ? Instant.now() : r.getReviewedAt());
        r.setApprovedAt(Instant.now());
        createAllocations(r, approved);
        addEvent(r, "REFUND_APPROVED", "Approved for " + approved + " " + r.getCurrency() + "." + noteSuffix(r.getAdminNote()));
        notifyRefund(r, RefundRequestStatus.APPROVED, NotificationSeverity.SUCCESS, "Refund approved",
                "Refund " + r.getRequestNumber() + " was approved for " + approved + " " + r.getCurrency() + ".");
        notifyRefundSellers(r, RefundRequestStatus.APPROVED, NotificationSeverity.WARNING, "Refund approved");
        return response(r);
    }

    @Transactional
    public RefundResponse reject(Long id, RejectRequest request) {
        RefundRequest r = get(id);
        require(r, RefundRequestStatus.REQUESTED, RefundRequestStatus.UNDER_REVIEW);
        r.setStatus(RefundRequestStatus.REJECTED);
        r.setAdminNote(request.adminNote().trim());
        r.setReviewedAt(r.getReviewedAt() == null ? Instant.now() : r.getReviewedAt());
        r.setRejectedAt(Instant.now());
        addEvent(r, "REFUND_REJECTED", r.getAdminNote());
        notifyRefund(r, RefundRequestStatus.REJECTED, NotificationSeverity.ERROR, "Refund rejected",
                "Refund " + r.getRequestNumber() + " was not approved.");
        return response(r);
    }

    @Transactional
    public RefundResponse process(Long id) {
        RefundRequest r = get(id);
        require(r, RefundRequestStatus.APPROVED);
        r.setStatus(RefundRequestStatus.PROCESSING);
        r.setProcessingAt(Instant.now());
        addEvent(r, "REFUND_PROCESSING", "Refund processing started.");
        notifyRefund(r, RefundRequestStatus.PROCESSING, NotificationSeverity.WARNING, "Refund processing",
                "Refund " + r.getRequestNumber() + " is being processed.");
        return response(r);
    }

    @Transactional
    public RefundResponse complete(Long id, CompleteRequest request) {
        RefundRequest r = get(id);
        require(r, RefundRequestStatus.APPROVED, RefundRequestStatus.PROCESSING);
        if (r.getApprovedAmount() == null) throw new IllegalStateException("Refund has no approved amount.");
        List<RefundSellerAllocation> rows = allocations.findByRefundRequestIdOrderByIdAsc(r.getId());
        if (rows.isEmpty()) throw new IllegalStateException("Refund has no seller allocations.");

        String reason = "Refund " + r.getRequestNumber() + " completed. Reason: " + r.getReasonCode().name();
        for (RefundSellerAllocation a : rows) {
            financialEngine.recordRefund(a.getSellerOrder().getId(), a.getAmount(), reason);
            cancelUnpaidSettlementIfNeeded(a.getSellerOrder().getId(), reason);
        }

        Payment payment = payments.findByOrderId(r.getOrder().getId()).orElseThrow(() -> new ResourceNotFoundException("Payment not found."));
        BigDecimal prior = completedRefundTotal(r.getOrder().getId());
        BigDecimal totalAfter = prior.add(r.getApprovedAmount());
        if (totalAfter.compareTo(payment.getAmount()) >= 0) {
            payment.setStatus(PaymentStatus.REFUNDED);
            r.getOrder().setStatus(OrderStatus.REFUNDED);
        } else {
            payment.setStatus(PaymentStatus.PARTIALLY_REFUNDED);
        }

        r.setProvider(request.provider().trim());
        r.setProviderReference(request.providerReference().trim());
        if (request.adminNote() != null && !request.adminNote().isBlank()) r.setAdminNote(request.adminNote().trim());
        r.setStatus(RefundRequestStatus.COMPLETED);
        r.setCompletedAt(Instant.now());
        addEvent(r, "REFUND_COMPLETED", "Refund completed via " + r.getProvider() + ". Reference: " + r.getProviderReference() + ".");
        notifyRefund(r, RefundRequestStatus.COMPLETED, NotificationSeverity.SUCCESS, "Refund completed",
                "Refund " + r.getRequestNumber() + " has been completed.");
        notifyRefundSellers(r, RefundRequestStatus.COMPLETED, NotificationSeverity.SUCCESS, "Refund completed");
        return response(r);
    }

    @Transactional(readOnly = true)
    public List<SellerRefundResponse> sellerList(Jwt jwt) {
        SellerProfile seller = currentSeller(jwt);
        return allocations.findBySellerOrderSellerIdOrderByCreatedAtDesc(seller.getId()).stream().map(a -> {
            RefundRequest r = a.getRefundRequest();
            return new SellerRefundResponse(r.getId(), r.getRequestNumber(), r.getOrder().getId(), r.getOrder().getOrderNumber(),
                    a.getSellerOrder().getId(), a.getAmount(), a.getCurrency(), r.getStatus(), r.getReasonCode(), r.getRequestedAt(), r.getCompletedAt());
        }).toList();
    }

    private void createAllocations(RefundRequest r, BigDecimal approved) {
        if (!allocations.findByRefundRequestIdOrderByIdAsc(r.getId()).isEmpty()) return;
        List<SellerOrder> rows = sellerOrders.findByOrderIdOrderByIdAsc(r.getOrder().getId());
        if (rows.isEmpty()) throw new IllegalStateException("Order has no seller orders to allocate refund against.");
        BigDecimal total = rows.stream().map(SellerOrder::getTotalAmount).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (total.signum() <= 0) throw new IllegalStateException("Order seller totals are invalid for refund allocation.");
        BigDecimal allocated = BigDecimal.ZERO;
        for (int i = 0; i < rows.size(); i++) {
            SellerOrder so = rows.get(i);
            BigDecimal amount = (i == rows.size() - 1)
                    ? approved.subtract(allocated)
                    : approved.multiply(so.getTotalAmount()).divide(total, 2, RoundingMode.HALF_UP);
            if (amount.signum() <= 0) continue;
            FinancialSnapshot snapshot = snapshots.findBySellerOrderId(so.getId()).orElseThrow(() -> new ResourceNotFoundException("Financial snapshot not found for seller order " + so.getId() + "."));
            BigDecimal remainingForSeller = snapshot.getBuyerTotal().subtract(snapshot.getRefundAmount() == null ? BigDecimal.ZERO : snapshot.getRefundAmount());
            if (amount.compareTo(remainingForSeller) > 0) amount = remainingForSeller;
            if (amount.signum() <= 0) continue;
            RefundSellerAllocation a = new RefundSellerAllocation();
            a.setRefundRequest(r); a.setSellerOrder(so); a.setFinancialSnapshot(snapshot); a.setAmount(amount); a.setCurrency(r.getCurrency());
            allocations.save(a);
            allocated = allocated.add(amount);
        }
        if (allocated.compareTo(approved) != 0) throw new IllegalStateException("Unable to allocate the full approved refund across seller orders.");
    }

    private void cancelUnpaidSettlementIfNeeded(Long sellerOrderId, String reason) {
        for (var s : settlements.findBySellerOrderIdOrderByCreatedAtDesc(sellerOrderId)) {
            if (s.getStatus() == SellerSettlementStatus.REQUESTED || s.getStatus() == SellerSettlementStatus.PROCESSING) {
                s.setStatus(SellerSettlementStatus.CANCELLED);
                SellerSettlementEvent e = new SellerSettlementEvent();
                e.setSettlement(s); e.setEventType("SETTLEMENT_CANCELLED_FOR_REFUND"); e.setNote(reason); e.setOccurredAt(Instant.now()); settlementEvents.save(e);
            }
        }
    }

    private void notifyRefund(RefundRequest refund, RefundRequestStatus status, NotificationSeverity severity,
                              String title, String message) {
        notificationService.notifyUser(refund.getBuyer().getId(), NotificationType.REFUND, severity, title, message,
                "REFUND_REQUEST", refund.getId().toString(), "/buyer/refunds", null,
                "refund:" + refund.getId() + ":" + status + ":buyer");
    }

    private void notifyRefundSellers(RefundRequest refund, RefundRequestStatus status,
                                     NotificationSeverity severity, String title) {
        allocations.findByRefundRequestIdOrderByIdAsc(refund.getId()).stream()
                .map(a -> a.getSellerOrder().getSeller()).distinct().forEach(seller ->
                        notificationService.notifyUser(seller.getUser().getId(), NotificationType.REFUND, severity, title,
                                "Refund " + refund.getRequestNumber() + " for order " + refund.getOrder().getOrderNumber() + " is " + status.name().toLowerCase().replace('_', ' ') + ".",
                                "REFUND_REQUEST", refund.getId().toString(), "/seller/refunds", null,
                                "refund:" + refund.getId() + ":" + status + ":seller:" + seller.getId()));
    }

    private RefundResponse response(RefundRequest r) {
        var ev = events.findByRefundRequestIdOrderByOccurredAtAscIdAsc(r.getId()).stream()
                .map(x -> new RefundEventResponse(x.getId(), x.getEventType(), x.getNote(), x.getOccurredAt())).toList();
        var ed = evidence.findByRefundRequestIdOrderByIdAsc(r.getId()).stream()
                .map(x -> new RefundEvidenceResponse(x.getId(), x.getEvidenceType(), x.getReferenceUrl(), x.getNote(), x.getCreatedAt())).toList();
        var al = allocations.findByRefundRequestIdOrderByIdAsc(r.getId()).stream()
                .map(x -> new RefundAllocationResponse(x.getId(), x.getSellerOrder().getId(), x.getFinancialSnapshot().getId(), x.getAmount(), x.getCurrency())).toList();
        return new RefundResponse(r.getId(), r.getRequestNumber(), r.getOrder().getId(), r.getOrder().getOrderNumber(), r.getBuyer().getId(),
                r.getType(), r.getStatus(), r.getReasonCode(), r.getReasonDetails(), r.getRequestedAmount(), r.getApprovedAmount(), r.getCurrency(),
                r.getAdminNote(), r.getProvider(), r.getProviderReference(), r.getRequestedAt(), r.getReviewedAt(), r.getApprovedAt(), r.getRejectedAt(),
                r.getProcessingAt(), r.getCompletedAt(), r.getCancelledAt(), ed, al, ev);
    }

    private RefundRequest get(Long id) { return refunds.findById(id).orElseThrow(() -> new ResourceNotFoundException("Refund request not found.")); }
    private User currentBuyer(Jwt jwt) { return users.findById(Long.valueOf(jwt.getSubject())).orElseThrow(() -> new ResourceNotFoundException("Buyer account not found.")); }
    private SellerProfile currentSeller(Jwt jwt) {
        SellerProfile s = sellers.findByUserId(Long.valueOf(jwt.getSubject())).orElseThrow(() -> new ResourceNotFoundException("Seller profile not found."));
        if (s.getVerificationStatus() != VerificationStatus.VERIFIED || s.getStatus() != ProfileStatus.ACTIVE) throw new IllegalStateException("Seller account must be active and verified.");
        return s;
    }
    private BigDecimal completedRefundTotal(Long orderId) {
        return refunds.findByOrderIdAndStatusOrderByCreatedAtAsc(orderId, RefundRequestStatus.COMPLETED).stream()
                .map(RefundRequest::getApprovedAmount).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
    private void addEvent(RefundRequest r, String type, String note) { RefundEvent e = new RefundEvent(); e.setRefundRequest(r); e.setEventType(type); e.setNote(clean(note)); e.setOccurredAt(Instant.now()); events.save(e); }
    private void addEvidence(RefundRequest r, EvidenceRequest request) {
        if ((request.referenceUrl() == null || request.referenceUrl().isBlank()) && (request.note() == null || request.note().isBlank())) return;
        RefundEvidence e = new RefundEvidence(); e.setRefundRequest(r); e.setEvidenceType(request.evidenceType() == null || request.evidenceType().isBlank() ? "URL" : request.evidenceType().trim()); e.setReferenceUrl(clean(request.referenceUrl())); e.setNote(clean(request.note())); evidence.save(e);
    }
    private void require(RefundRequest r, RefundRequestStatus... statuses) { for (var s : statuses) if (r.getStatus() == s) return; throw new IllegalStateException("Invalid refund state transition from " + r.getStatus() + "."); }
    private String newRequestNumber() { return "RF-" + LocalDate.now(ZoneOffset.UTC).format(DateTimeFormatter.BASIC_ISO_DATE) + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT); }
    private String clean(String v) { return v == null || v.isBlank() ? null : v.trim(); }
    private String noteSuffix(String v) { return v == null || v.isBlank() ? "" : " " + v.trim(); }
}
