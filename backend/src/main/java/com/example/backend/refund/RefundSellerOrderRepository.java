package com.example.backend.refund;

import com.example.backend.order.SellerOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface RefundSellerOrderRepository extends JpaRepository<SellerOrder, Long> {
    List<SellerOrder> findByOrderIdOrderByIdAsc(Long orderId);
}
