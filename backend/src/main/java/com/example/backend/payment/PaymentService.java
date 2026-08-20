package com.example.backend.payment;

import com.example.backend.common.exception.ResourceNotFoundException;
import com.example.backend.finance.engine.FinancialEngineService;
import com.example.backend.order.*;
import com.example.backend.payment.dto.*;
import com.example.backend.payment.daraja.DarajaStkClient;
import com.example.backend.payment.daraja.DarajaStkQueryClient;
import com.example.backend.payment.daraja.dto.DarajaStkPushResponse;
import com.example.backend.payment.daraja.dto.DarajaStkQueryResponse;
import com.example.backend.payment.daraja.dto.DarajaStkCallbackRequest;
import com.example.backend.user.*;
import com.example.backend.notification.NotificationService;
import com.example.backend.notification.NotificationSeverity;
import com.example.backend.notification.NotificationType;
import com.example.backend.trustsafety.RiskDetectionService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class PaymentService {
    private final PaymentRepository payments;
    private final PaymentAttemptRepository attempts;
    private final MarketplaceOrderRepository orders;
    private final SellerOrderRepository sellerOrders;
    private final FinancialEngineService financialEngineService;
    private final UserRepository users;
    private final DarajaStkClient darajaStkClient;
    private final DarajaStkQueryClient darajaStkQueryClient;
    private final NotificationService notificationService;
    private final RiskDetectionService riskDetectionService;

    @Value("${app.payment.daraja-reconcile-after-seconds:60}")
    private long darajaReconcileAfterSeconds = 60;

    public PaymentService(
            PaymentRepository payments,
            PaymentAttemptRepository attempts,
            MarketplaceOrderRepository orders,
            SellerOrderRepository sellerOrders,
            FinancialEngineService financialEngineService,
            UserRepository users,
            DarajaStkClient darajaStkClient,
            DarajaStkQueryClient darajaStkQueryClient,
            NotificationService notificationService,
            RiskDetectionService riskDetectionService
    ) {
        this.payments = payments;
        this.attempts = attempts;
        this.orders = orders;
        this.sellerOrders = sellerOrders;
        this.financialEngineService = financialEngineService;
        this.users = users;
        this.darajaStkClient = darajaStkClient;
        this.darajaStkQueryClient = darajaStkQueryClient;
        this.notificationService = notificationService;
        this.riskDetectionService = riskDetectionService;
    }

    @Transactional
    public PaymentResponse createOrRetry(Jwt jwt, Long orderId, CreatePaymentRequest request) {
        User buyer = currentBuyer(jwt);

        MarketplaceOrder order = orders.findByIdAndBuyerId(orderId, buyer.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Order not found."));

        if (order.getStatus() == OrderStatus.PAID) {
            Payment existingPaid = payments.findByOrderId(order.getId())
                    .orElseThrow(() -> new IllegalStateException("Paid order has no payment record."));
            return response(existingPaid);
        }

        if (order.getStatus() != OrderStatus.PENDING_PAYMENT) {
            throw new IllegalStateException("This order is not awaiting payment.");
        }

        if (order.getPaymentDueAt().isBefore(Instant.now())) {
            throw new IllegalStateException("This order payment window has expired.");
        }

        String idempotencyKey = request.idempotencyKey().trim();

        Optional<PaymentAttempt> duplicateAttempt = attempts.findByIdempotencyKey(idempotencyKey);
        if (duplicateAttempt.isPresent()) {
            Payment duplicatePayment = duplicateAttempt.get().getPayment();
            if (!duplicatePayment.getBuyer().getId().equals(buyer.getId())
                    || !duplicatePayment.getOrder().getId().equals(order.getId())) {
                throw new IllegalArgumentException("Payment idempotency key is already in use.");
            }
            return response(duplicatePayment);
        }

        Payment payment = payments.findByOrderId(order.getId()).orElse(null);

        if (payment == null) {
            payment = new Payment();
            payment.setOrder(order);
            payment.setBuyer(buyer);
            payment.setPaymentReference(newPaymentReference());
            payment.setMethod(request.method());
            payment.setProvider(request.method() == PaymentMethod.MPESA
                    ? PaymentProvider.MPESA_DARAJA
                    : PaymentProvider.MANUAL_TEST);
            payment.setStatus(PaymentStatus.PENDING);
            payment.setAmount(order.getTotalAmount());
            payment.setCurrency("KES");
            payment = payments.saveAndFlush(payment);
        } else {
            if (payment.getStatus() == PaymentStatus.PAID) return response(payment);

            if (payment.getStatus() == PaymentStatus.PENDING
                    || payment.getStatus() == PaymentStatus.PROCESSING) {
                return response(payment);
            }

            if (payment.getStatus() != PaymentStatus.FAILED) {
                throw new IllegalStateException("Payment cannot be retried from status " + payment.getStatus() + ".");
            }

            payment.setMethod(request.method());
            payment.setProvider(request.method() == PaymentMethod.MPESA
                    ? PaymentProvider.MPESA_DARAJA
                    : PaymentProvider.MANUAL_TEST);
            payment.setStatus(PaymentStatus.PENDING);
        }

        PaymentAttempt attempt = new PaymentAttempt();
        attempt.setPayment(payment);
        attempt.setAttemptNumber((int) attempts.countByPaymentId(payment.getId()) + 1);
        attempt.setIdempotencyKey(idempotencyKey);
        attempt.setProvider(
                request.method() == PaymentMethod.MPESA
                        ? PaymentProvider.MPESA_DARAJA
                        : PaymentProvider.MANUAL_TEST
        );
        attempt.setMethod(request.method());
        attempt.setStatus(PaymentAttemptStatus.CREATED);
        attempt.setInitiatedAt(Instant.now());
        attempt = attempts.saveAndFlush(attempt);

        if (request.method() == PaymentMethod.MPESA) {
            String phoneNumber = normalizeMpesaPhone(request.phoneNumber());

            long stkAmount;
            try {
                stkAmount = payment.getAmount().longValueExact();
            } catch (ArithmeticException ex) {
                throw new IllegalStateException(
                        "M-PESA STK Push requires a whole-number KES amount.",
                        ex
                );
            }

            DarajaStkPushResponse stk = darajaStkClient.push(
                    phoneNumber,
                    stkAmount,
                    payment.getPaymentReference()
            );

            attempt.setMerchantRequestId(stk.MerchantRequestID());
            attempt.setCheckoutRequestId(stk.CheckoutRequestID());
            attempt.setProviderReference(stk.CheckoutRequestID());
            attempt.setStatus(PaymentAttemptStatus.SUBMITTED);

            payment.setProvider(PaymentProvider.MPESA_DARAJA);
            payment.setStatus(PaymentStatus.PROCESSING);
        }

        return response(payment);
    }

    @Transactional(readOnly = true)
    public PaymentResponse buyerPayment(Jwt jwt, Long paymentId) {
        User buyer = currentBuyer(jwt);
        return response(payments.findByIdAndBuyerId(paymentId, buyer.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found.")));
    }

    @Transactional(readOnly = true)
    public PaymentResponse buyerOrderPayment(Jwt jwt, Long orderId) {
        User buyer = currentBuyer(jwt);
        return response(payments.findByOrderIdAndBuyerId(orderId, buyer.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found.")));
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> adminPayments() {
        return payments.findAllByOrderByCreatedAtDesc().stream().map(this::response).toList();
    }

    @Transactional(readOnly = true)
    public PaymentResponse adminPayment(Long paymentId) {
        return response(payments.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found.")));
    }


    @Transactional
    public void handleDarajaCallback(
            DarajaStkCallbackRequest request
    ) {
        if (request == null
                || request.Body() == null
                || request.Body().stkCallback() == null) {
            throw new IllegalArgumentException(
                    "Invalid Daraja callback payload."
            );
        }

        DarajaStkCallbackRequest.StkCallback callback =
                request.Body().stkCallback();

        if (callback.CheckoutRequestID() == null
                || callback.CheckoutRequestID().isBlank()) {
            throw new IllegalArgumentException(
                    "Daraja callback is missing CheckoutRequestID."
            );
        }

        PaymentAttempt attempt = attempts
                .findByCheckoutRequestId(callback.CheckoutRequestID())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Payment attempt not found for Daraja callback."
                ));

        Payment payment = attempt.getPayment();

        if (attempt.getProvider() != PaymentProvider.MPESA_DARAJA
                || payment.getProvider() != PaymentProvider.MPESA_DARAJA) {
            throw new IllegalStateException(
                    "Daraja callback does not belong to an M-PESA payment."
            );
        }

        Integer resultCode = callback.ResultCode();
        if (resultCode == null) {
            throw new IllegalArgumentException(
                    "Daraja callback is missing ResultCode."
            );
        }

        // Provider callbacks may be retried and may arrive after STK Query already
        // reconciled the transaction. If a late success callback contains the real
        // M-PESA receipt, enrich the already-paid attempt without replaying finance.
        if (payment.getStatus() == PaymentStatus.PAID
                || attempt.getStatus() == PaymentAttemptStatus.SUCCEEDED) {
            if (resultCode == 0) {
                String lateReceipt = request.metadataReceiptNumber();
                if (lateReceipt != null && !lateReceipt.isBlank()) {
                    attempt.setProviderReference(lateReceipt.trim());
                }
            }
            return;
        }

        PaymentAttempt latestAttempt = attempts
                .findTopByPaymentIdOrderByAttemptNumberDesc(payment.getId())
                .orElse(attempt);
        boolean isLatestAttempt = Objects.equals(latestAttempt.getId(), attempt.getId());

        Instant now = Instant.now();

        if (resultCode == 0) {
            String receipt = request.metadataReceiptNumber();
            finalizeDarajaSuccess(
                    payment,
                    attempt,
                    receipt == null || receipt.isBlank()
                            ? callback.CheckoutRequestID()
                            : receipt.trim(),
                    now
            );
            return;
        }

        // Duplicate terminal failure/cancellation callbacks are harmless.
        if (attempt.getStatus() == PaymentAttemptStatus.FAILED
                || attempt.getStatus() == PaymentAttemptStatus.CANCELLED) {
            return;
        }

        attempt.setStatus(PaymentAttemptStatus.FAILED);
        attempt.setFailureCode("DARAJA_" + resultCode);
        attempt.setFailureMessage(
                callback.ResultDesc() == null
                        ? "Daraja STK Push failed."
                        : callback.ResultDesc().trim()
        );
        attempt.setCompletedAt(now);

        // Only the latest attempt may move the payment back to FAILED. An older
        // callback that arrives after a retry has started is recorded on that old
        // attempt, but it cannot overwrite the current payment lifecycle.
        if (isLatestAttempt) {
            boolean transitioned = payment.getStatus() != PaymentStatus.FAILED;
            payment.setStatus(PaymentStatus.FAILED);
            if (transitioned) notifyPaymentFailed(payment, attempt);
        }
    }

    @Transactional
    public PaymentResponse manualConfirm(Long paymentId, ManualConfirmPaymentRequest request) {
        Payment payment = payments.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found."));

        if (payment.getProvider() != PaymentProvider.MANUAL_TEST) {
            throw new IllegalStateException("Only MANUAL_TEST payments may be manually confirmed.");
        }

        if (payment.getStatus() == PaymentStatus.PAID) return response(payment);

        if (payment.getStatus() != PaymentStatus.PENDING
                && payment.getStatus() != PaymentStatus.PROCESSING
                && payment.getStatus() != PaymentStatus.FAILED) {
            throw new IllegalStateException("Payment cannot be confirmed from status " + payment.getStatus() + ".");
        }

        MarketplaceOrder order = payment.getOrder();

        if (order.getStatus() != OrderStatus.PENDING_PAYMENT) {
            throw new IllegalStateException("Order is not awaiting payment. Current status: " + order.getStatus() + ".");
        }

        PaymentAttempt attempt = attempts.findTopByPaymentIdOrderByAttemptNumberDesc(payment.getId())
                .orElseThrow(() -> new IllegalStateException("Payment has no attempt."));

        Instant now = Instant.now();

        attempt.setStatus(PaymentAttemptStatus.SUCCEEDED);
        attempt.setProviderReference(blankToNull(request.providerReference()));
        attempt.setCompletedAt(now);

        payment.setStatus(PaymentStatus.PAID);
        payment.setPaidAt(now);
        order.setStatus(OrderStatus.PAID);

        List<SellerOrder> orderSellerOrders = sellerOrders.findByOrderIdOrderByIdAsc(order.getId());

        if (orderSellerOrders.isEmpty()) {
            throw new IllegalStateException("Order has no SellerOrders.");
        }

        for (SellerOrder sellerOrder : orderSellerOrders) {
            if (sellerOrder.getStatus() == SellerOrderStatus.PENDING_PAYMENT) {
                sellerOrder.setStatus(SellerOrderStatus.NEW);
            }

            financialEngineService.recordPaymentConfirmed(
                    sellerOrder.getId(),
                    sellerOrder.getTotalAmount(),
                    BigDecimal.ZERO
            );
        }

        notifyPaymentSucceeded(payment, orderSellerOrders);

        return response(payment);
    }

    @Transactional
    public PaymentResponse manualFail(Long paymentId, ManualFailPaymentRequest request) {
        Payment payment = payments.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found."));

        if (payment.getProvider() != PaymentProvider.MANUAL_TEST) {
            throw new IllegalStateException("Only MANUAL_TEST payments may be manually failed.");
        }

        if (payment.getStatus() == PaymentStatus.PAID) {
            throw new IllegalStateException("A paid payment cannot be failed.");
        }

        PaymentAttempt attempt = attempts.findTopByPaymentIdOrderByAttemptNumberDesc(payment.getId())
                .orElseThrow(() -> new IllegalStateException("Payment has no attempt."));

        attempt.setStatus(PaymentAttemptStatus.FAILED);
        attempt.setFailureCode(request.failureCode().trim());
        attempt.setFailureMessage(request.failureMessage().trim());
        attempt.setCompletedAt(Instant.now());
        boolean transitioned = payment.getStatus() != PaymentStatus.FAILED;
        payment.setStatus(PaymentStatus.FAILED);
        if (transitioned) notifyPaymentFailed(payment, attempt);

        return response(payment);
    }

    @Scheduled(fixedDelayString = "${app.payment.daraja-reconcile-scan-ms:15000}")
    @Transactional
    public void reconcileDarajaAttempts() {
        Instant cutoff = Instant.now().minusSeconds(Math.max(30, darajaReconcileAfterSeconds));

        List<PaymentAttemptStatus> activeStatuses = List.of(
                PaymentAttemptStatus.SUBMITTED,
                PaymentAttemptStatus.PENDING
        );

        LinkedHashMap<Long, PaymentAttempt> candidates = new LinkedHashMap<>();
        for (PaymentAttempt attempt :
                attempts.findByStatusInAndInitiatedAtBefore(activeStatuses, cutoff)) {
            candidates.put(attempt.getId(), attempt);
        }

        // 24C created DARAJA_TIMEOUT records before query reconciliation existed.
        // Revisit those attempts too, so already-deducted payments can self-heal
        // after this upgrade instead of requiring another STK charge.
        for (PaymentAttempt attempt : attempts.findByProviderAndFailureCode(
                PaymentProvider.MPESA_DARAJA,
                "DARAJA_TIMEOUT"
        )) {
            candidates.put(attempt.getId(), attempt);
        }

        for (PaymentAttempt attempt : candidates.values()) {
            Payment payment = attempt.getPayment();

            if (attempt.getProvider() != PaymentProvider.MPESA_DARAJA
                    || payment.getProvider() != PaymentProvider.MPESA_DARAJA
                    || payment.getStatus() == PaymentStatus.PAID
                    || attempt.getCheckoutRequestId() == null
                    || attempt.getCheckoutRequestId().isBlank()) {
                continue;
            }

            OrderStatus orderStatus = payment.getOrder().getStatus();
            if (orderStatus == OrderStatus.CANCELLED
                    || orderStatus == OrderStatus.PAYMENT_EXPIRED) {
                continue;
            }

            reconcileDarajaAttempt(attempt);
        }
    }

    private void reconcileDarajaAttempt(PaymentAttempt attempt) {
        Payment payment = attempt.getPayment();

        try {
            DarajaStkQueryResponse query =
                    darajaStkQueryClient.query(attempt.getCheckoutRequestId());

            Integer resultCode = query.numericResultCode();

            // A successful query is authoritative even when the callback was lost.
            if (resultCode != null && resultCode == 0) {
                finalizeDarajaSuccess(
                        payment,
                        attempt,
                        attempt.getCheckoutRequestId(),
                        Instant.now()
                );
                return;
            }

            // Some query responses mean the transaction is still being processed.
            // Silence or an indeterminate query must never be treated as failure.
            if (resultCode == null || resultCode == 499) {
                markDarajaReconciling(payment, attempt);
                return;
            }

            // A concrete non-zero ResultCode from STK Query is a provider-confirmed
            // terminal outcome such as cancellation, timeout, insufficient funds,
            // or wrong PIN. Only then is retry safe.
            markDarajaQueryFailure(payment, attempt, resultCode, query.ResultDesc());
        } catch (RuntimeException ex) {
            // Network/OAuth/query errors are uncertainty, not payment failure.
            // Keep the order locked against another charge and try again later.
            markDarajaReconciling(payment, attempt);
        }
    }

    private void markDarajaReconciling(Payment payment, PaymentAttempt attempt) {
        if (attempt.getStatus() != PaymentAttemptStatus.SUCCEEDED) {
            attempt.setStatus(PaymentAttemptStatus.PENDING);
            attempt.setFailureCode("DARAJA_RECONCILING");
            attempt.setFailureMessage(
                    "M-PESA confirmation is delayed. NexaMarket is verifying this transaction."
            );
            attempt.setCompletedAt(null);
        }

        if (payment.getStatus() != PaymentStatus.PAID) {
            payment.setStatus(PaymentStatus.PROCESSING);
        }
    }

    private void markDarajaQueryFailure(
            Payment payment,
            PaymentAttempt attempt,
            int resultCode,
            String resultDesc
    ) {
        Instant now = Instant.now();
        attempt.setStatus(PaymentAttemptStatus.FAILED);
        attempt.setFailureCode("DARAJA_" + resultCode);
        attempt.setFailureMessage(
                resultDesc == null || resultDesc.isBlank()
                        ? "M-PESA confirmed that this payment attempt did not complete."
                        : resultDesc.trim()
        );
        attempt.setCompletedAt(now);

        PaymentAttempt latestAttempt = attempts
                .findTopByPaymentIdOrderByAttemptNumberDesc(payment.getId())
                .orElse(attempt);

        if (Objects.equals(latestAttempt.getId(), attempt.getId())
                && payment.getStatus() != PaymentStatus.PAID) {
            boolean transitioned = payment.getStatus() != PaymentStatus.FAILED;
            payment.setStatus(PaymentStatus.FAILED);
            if (transitioned) notifyPaymentFailed(payment, attempt);
        }
    }

    private void finalizeDarajaSuccess(
            Payment payment,
            PaymentAttempt attempt,
            String providerReference,
            Instant now
    ) {
        if (payment.getStatus() == PaymentStatus.PAID) return;

        MarketplaceOrder order = payment.getOrder();
        if (order.getStatus() != OrderStatus.PENDING_PAYMENT) {
            return;
        }

        attempt.setStatus(PaymentAttemptStatus.SUCCEEDED);
        attempt.setCompletedAt(now);
        attempt.setFailureCode(null);
        attempt.setFailureMessage(null);
        attempt.setProviderReference(
                providerReference == null || providerReference.isBlank()
                        ? attempt.getCheckoutRequestId()
                        : providerReference.trim()
        );

        cancelOtherOpenAttemptsAfterSuccess(payment, attempt, now);

        payment.setStatus(PaymentStatus.PAID);
        payment.setPaidAt(now);
        order.setStatus(OrderStatus.PAID);

        List<SellerOrder> rows = sellerOrders.findByOrderIdOrderByIdAsc(order.getId());
        if (rows.isEmpty()) {
            throw new IllegalStateException("Order has no SellerOrders.");
        }

        for (SellerOrder sellerOrder : rows) {
            if (sellerOrder.getStatus() == SellerOrderStatus.PENDING_PAYMENT) {
                sellerOrder.setStatus(SellerOrderStatus.NEW);
            }

            financialEngineService.recordPaymentConfirmed(
                    sellerOrder.getId(),
                    sellerOrder.getTotalAmount(),
                    BigDecimal.ZERO
            );
        }
        notifyPaymentSucceeded(payment, rows);
    }

    private void notifyPaymentSucceeded(Payment payment, List<SellerOrder> rows) {
        MarketplaceOrder order = payment.getOrder();
        notificationService.notifyUser(payment.getBuyer().getId(), NotificationType.PAYMENT, NotificationSeverity.SUCCESS,
                "Payment confirmed", "Payment for order " + order.getOrderNumber() + " has been confirmed.",
                "ORDER", order.getId().toString(), "/buyer/orders/" + order.getId(), null,
                "payment:" + payment.getId() + ":PAID:buyer");
        notificationService.notifyUser(payment.getBuyer().getId(), NotificationType.ORDER, NotificationSeverity.SUCCESS,
                "Order confirmed", "Order " + order.getOrderNumber() + " is confirmed and being prepared.",
                "ORDER", order.getId().toString(), "/buyer/orders/" + order.getId(), null,
                "order:" + order.getId() + ":PAID:buyer");
        for (SellerOrder sellerOrder : rows) {
            notificationService.notifyUser(sellerOrder.getSeller().getUser().getId(), NotificationType.ORDER, NotificationSeverity.SUCCESS,
                    "New order received", "Paid order " + order.getOrderNumber() + " is awaiting preparation.",
                    "SELLER_ORDER", sellerOrder.getId().toString(), "/seller/orders/" + sellerOrder.getId(), null,
                    "seller-order:" + sellerOrder.getId() + ":NEW:seller");
        }
    }

    private void notifyPaymentFailed(Payment payment, PaymentAttempt attempt) {
        MarketplaceOrder order = payment.getOrder();
        notificationService.notifyUser(payment.getBuyer().getId(), NotificationType.PAYMENT, NotificationSeverity.ERROR,
                "Payment failed", "Payment for order " + order.getOrderNumber() + " did not complete. You can try again.",
                "PAYMENT", payment.getId().toString(), "/buyer/orders/" + order.getId(), null,
                "payment-attempt:" + attempt.getId() + ":FAILED:buyer");
        riskDetectionService.paymentFailed(payment, attempt);
    }

    @Scheduled(fixedDelayString = "${app.payment.closed-order-sync-ms:60000}")
    @Transactional
    public void syncClosedOrders() {
        List<PaymentStatus> openStatuses = List.of(
                PaymentStatus.PENDING,
                PaymentStatus.PROCESSING,
                PaymentStatus.FAILED
        );

        for (Payment payment : payments.findByStatusIn(openStatuses)) {
            OrderStatus orderStatus = payment.getOrder().getStatus();

            if (orderStatus == OrderStatus.PAYMENT_EXPIRED) {
                closePayment(payment, PaymentStatus.EXPIRED);
            } else if (orderStatus == OrderStatus.CANCELLED) {
                closePayment(payment, PaymentStatus.CANCELLED);
            }
        }
    }

    private void closePayment(Payment payment, PaymentStatus target) {
        if (payment.getStatus() == PaymentStatus.PAID) return;
        payment.setStatus(target);

        attempts.findTopByPaymentIdOrderByAttemptNumberDesc(payment.getId())
                .ifPresent(attempt -> {
                    if (attempt.getStatus() != PaymentAttemptStatus.SUCCEEDED
                            && attempt.getStatus() != PaymentAttemptStatus.FAILED
                            && attempt.getStatus() != PaymentAttemptStatus.CANCELLED) {
                        attempt.setStatus(PaymentAttemptStatus.CANCELLED);
                        attempt.setCompletedAt(Instant.now());
                    }
                });
    }

    private void cancelOtherOpenAttemptsAfterSuccess(
            Payment payment,
            PaymentAttempt winningAttempt,
            Instant completedAt
    ) {
        for (PaymentAttempt other :
                attempts.findByPaymentIdOrderByAttemptNumberAsc(payment.getId())) {
            if (Objects.equals(other.getId(), winningAttempt.getId())) {
                continue;
            }

            if (other.getStatus() == PaymentAttemptStatus.CREATED
                    || other.getStatus() == PaymentAttemptStatus.SUBMITTED
                    || other.getStatus() == PaymentAttemptStatus.PENDING) {
                other.setStatus(PaymentAttemptStatus.CANCELLED);
                other.setFailureCode("DARAJA_SUPERSEDED_BY_SUCCESS");
                other.setFailureMessage(
                        "Another M-PESA attempt for this payment was confirmed successfully."
                );
                other.setCompletedAt(completedAt);
            }
        }
    }

    private PaymentResponse response(Payment payment) {
        List<PaymentAttemptResponse> attemptRows =
                attempts.findByPaymentIdOrderByAttemptNumberAsc(payment.getId())
                        .stream()
                        .map(attempt -> new PaymentAttemptResponse(
                                attempt.getId(),
                                attempt.getAttemptNumber(),
                                attempt.getIdempotencyKey(),
                                attempt.getProvider(),
                                attempt.getMethod(),
                                attempt.getStatus(),
                                attempt.getProviderReference(),
                                attempt.getMerchantRequestId(),
                                attempt.getCheckoutRequestId(),
                                attempt.getFailureCode(),
                                attempt.getFailureMessage(),
                                attempt.getInitiatedAt(),
                                attempt.getCompletedAt()
                        ))
                        .toList();

        return new PaymentResponse(
                payment.getId(),
                payment.getOrder().getId(),
                payment.getOrder().getOrderNumber(),
                payment.getPaymentReference(),
                payment.getMethod(),
                payment.getProvider(),
                payment.getStatus(),
                payment.getAmount(),
                payment.getCurrency(),
                payment.getPaidAt(),
                payment.getCreatedAt(),
                payment.getUpdatedAt(),
                attemptRows
        );
    }

    private User currentBuyer(Jwt jwt) {
        User user = users.findById(Long.valueOf(jwt.getSubject()))
                .orElseThrow(() -> new ResourceNotFoundException("Buyer account not found."));
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new IllegalStateException("Buyer account is not active.");
        }
        return user;
    }


    private String normalizeMpesaPhone(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    "Phone number is required for M-PESA."
            );
        }

        String digits = value.replaceAll("[^0-9]", "");

        if (digits.startsWith("0") && digits.length() == 10) {
            digits = "254" + digits.substring(1);
        } else if (digits.startsWith("7") && digits.length() == 9) {
            digits = "254" + digits;
        } else if (digits.startsWith("1") && digits.length() == 9) {
            digits = "254" + digits;
        }

        if (!digits.matches("254(7|1)\\d{8}")) {
            throw new IllegalArgumentException(
                    "Enter a valid Kenyan M-PESA phone number."
            );
        }

        return digits;
    }

    private String newPaymentReference() {
        String day = LocalDate.now(ZoneOffset.UTC).format(DateTimeFormatter.BASIC_ISO_DATE);
        return "PAY-" + day + "-" + UUID.randomUUID().toString()
                .substring(0, 8).toUpperCase(Locale.ROOT);
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
