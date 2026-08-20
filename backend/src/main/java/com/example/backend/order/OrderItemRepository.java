package com.example.backend.order;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface OrderItemRepository extends JpaRepository<OrderItem,Long>{
    List<OrderItem> findByOrderIdOrderByIdAsc(Long orderId);
    List<OrderItem> findBySellerOrderIdOrderByIdAsc(Long sellerOrderId);

    @Query("""
        select case when count(oi) > 0 then true else false end
        from OrderItem oi
        where oi.order.buyer.id = :buyerUserId
          and oi.product.id = :productId
          and oi.sellerOrder.status = com.example.backend.order.SellerOrderStatus.DELIVERED
        """)
    boolean existsDeliveredPurchase(@Param("buyerUserId") Long buyerUserId, @Param("productId") Long productId);
}
