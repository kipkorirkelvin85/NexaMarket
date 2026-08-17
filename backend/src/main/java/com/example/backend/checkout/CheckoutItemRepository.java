package com.example.backend.checkout;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface CheckoutItemRepository extends JpaRepository<CheckoutItem,Long>{List<CheckoutItem> findByCheckoutSessionIdOrderByIdAsc(Long sessionId);}
