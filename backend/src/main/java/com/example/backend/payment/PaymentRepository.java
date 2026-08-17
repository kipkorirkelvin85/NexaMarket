package com.example.backend.payment;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    Optional<Payment> findByOrderId(Long orderId);
    Optional<Payment> findByIdAndBuyerId(Long id, Long buyerId);
    Optional<Payment> findByOrderIdAndBuyerId(Long orderId, Long buyerId);
    List<Payment> findAllByOrderByCreatedAtDesc();
    List<Payment> findByStatusIn(Collection<PaymentStatus> statuses);
}
