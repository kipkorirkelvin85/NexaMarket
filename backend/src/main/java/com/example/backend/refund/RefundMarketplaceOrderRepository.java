package com.example.backend.refund;

import com.example.backend.order.MarketplaceOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface RefundMarketplaceOrderRepository extends JpaRepository<MarketplaceOrder, Long> {
    Optional<MarketplaceOrder> findByIdAndBuyerId(Long id, Long buyerId);
}
