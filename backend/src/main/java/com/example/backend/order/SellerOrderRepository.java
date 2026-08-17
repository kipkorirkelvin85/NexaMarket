package com.example.backend.order;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface SellerOrderRepository extends JpaRepository<SellerOrder,Long>{
    List<SellerOrder> findByOrderIdOrderByIdAsc(Long orderId);
    List<SellerOrder> findBySellerIdOrderByCreatedAtDesc(Long sellerId);
    List<SellerOrder> findAllByOrderByCreatedAtDesc();
    Optional<SellerOrder> findByIdAndSellerId(Long id,Long sellerId);
}
