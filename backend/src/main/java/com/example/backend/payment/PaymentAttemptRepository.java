package com.example.backend.payment;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.*;

public interface PaymentAttemptRepository extends JpaRepository<PaymentAttempt, Long> {
    Optional<PaymentAttempt> findByIdempotencyKey(String idempotencyKey);
    List<PaymentAttempt> findByPaymentIdOrderByAttemptNumberAsc(Long paymentId);
    Optional<PaymentAttempt> findTopByPaymentIdOrderByAttemptNumberDesc(Long paymentId);
    Optional<PaymentAttempt> findByCheckoutRequestId(String checkoutRequestId);
    List<PaymentAttempt> findByProviderAndFailureCode(PaymentProvider provider, String failureCode);
    List<PaymentAttempt> findByStatusInAndInitiatedAtBefore(
            Collection<PaymentAttemptStatus> statuses,
            Instant initiatedAt
    );
    long countByPaymentId(Long paymentId);
    long countByPaymentBuyerIdAndStatusAndInitiatedAtAfter(Long buyerId, PaymentAttemptStatus status, Instant after);
}
