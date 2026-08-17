package com.example.backend.payment;

import com.example.backend.common.exception.ResourceNotFoundException;
import com.example.backend.finance.engine.FinancialEngineService;
import com.example.backend.order.*;
import com.example.backend.payment.dto.*;
import com.example.backend.payment.daraja.DarajaStkClient;
import com.example.backend.payment.daraja.dto.DarajaStkPushResponse;
import com.example.backend.payment.daraja.dto.DarajaStkCallbackRequest;
import com.example.backend.user.*;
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

    public PaymentService(
            PaymentRepository payments,
            PaymentAttemptRepository attempts,
            MarketplaceOrderRepository orders,
            SellerOrderRepository sellerOrders,
            FinancialEngineService financialEngineService,
            UserRepository users,
            DarajaStkClient darajaStkClient
    ) {
        this.payments = payments;
        this.attempts = attempts;
        this.orders = orders;
        this.sellerOrders = sellerOrders;
        this.financialEngineService = financialEngineService;
        this.users = users;
        this.darajaStkClient = darajaStkClient;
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

        if (payment.getStatus() == PaymentStatus.PAID
                || attempt.getStatus() == PaymentAttemptStatus.SUCCEEDED) {
            return;
        }

        Instant now = Instant.now();

        if (resultCode == 0) {
            MarketplaceOrder order = payment.getOrder();

            if (order.getStatus() != OrderStatus.PENDING_PAYMENT) {
                throw new IllegalStateException(
                        "Order is not awaiting payment. Current status: "
                                + order.getStatus() + "."
                );
            }

            String receipt = request.metadataReceiptNumber();

            attempt.setStatus(PaymentAttemptStatus.SUCCEEDED);
            attempt.setCompletedAt(now);
            attempt.setFailureCode(null);
            attempt.setFailureMessage(null);
            attempt.setProviderReference(
                    receipt == null || receipt.isBlank()
                            ? callback.CheckoutRequestID()
                            : receipt.trim()
            );

            payment.setStatus(PaymentStatus.PAID);
            payment.setPaidAt(now);
            order.setStatus(OrderStatus.PAID);

            List<SellerOrder> rows =
                    sellerOrders.findByOrderIdOrderByIdAsc(order.getId());

            if (rows.isEmpty()) {
                throw new IllegalStateException("Order has no SellerOrders.");
            }

            for (SellerOrder sellerOrder : rows) {
                if (sellerOrder.getStatus()
                        == SellerOrderStatus.PENDING_PAYMENT) {
                    sellerOrder.setStatus(SellerOrderStatus.NEW);
                }

                financialEngineService.recordPaymentConfirmed(
                        sellerOrder.getId(),
                        sellerOrder.getTotalAmount(),
                        BigDecimal.ZERO
                );
            }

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

        payment.setStatus(PaymentStatus.FAILED);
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
        payment.setStatus(PaymentStatus.FAILED);

        return response(payment);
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
