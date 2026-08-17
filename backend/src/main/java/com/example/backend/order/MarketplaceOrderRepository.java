package com.example.backend.order;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.Instant;
import java.util.*;
public interface MarketplaceOrderRepository extends JpaRepository<MarketplaceOrder,Long>{
    Optional<MarketplaceOrder> findByCheckoutSessionId(Long checkoutSessionId);
    Optional<MarketplaceOrder> findByIdAndBuyerId(Long id,Long buyerId);
    List<MarketplaceOrder> findByBuyerIdOrderByCreatedAtDesc(Long buyerId);
    List<MarketplaceOrder> findByStatusAndPaymentDueAtBefore(OrderStatus status,Instant now);
}
