package com.example.backend.checkout;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.Instant;
import java.util.*;
public interface CheckoutSessionRepository extends JpaRepository<CheckoutSession,Long>{
    Optional<CheckoutSession> findByBuyerIdAndIdempotencyKey(Long buyerId,String idempotencyKey);
    Optional<CheckoutSession> findByIdAndBuyerId(Long id,Long buyerId);
    List<CheckoutSession> findByBuyerIdAndStatus(Long buyerId,CheckoutStatus status);
    List<CheckoutSession> findByStatusAndExpiresAtBefore(CheckoutStatus status, Instant now);
}
