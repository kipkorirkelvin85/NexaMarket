package com.example.backend.payment;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface PaymentAttemptRepository extends JpaRepository<PaymentAttempt, Long> {
    Optional<PaymentAttempt> findByIdempotencyKey(String idempotencyKey);
    List<PaymentAttempt> findByPaymentIdOrderByAttemptNumberAsc(Long paymentId);
    Optional<PaymentAttempt> findTopByPaymentIdOrderByAttemptNumberDesc(Long paymentId);
    Optional<PaymentAttempt> findByCheckoutRequestId(String checkoutRequestId);
    long countByPaymentId(Long paymentId);
}
