package com.example.backend.order;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface OrderItemRepository extends JpaRepository<OrderItem,Long>{
    List<OrderItem> findByOrderIdOrderByIdAsc(Long orderId);
    List<OrderItem> findBySellerOrderIdOrderByIdAsc(Long sellerOrderId);
}
