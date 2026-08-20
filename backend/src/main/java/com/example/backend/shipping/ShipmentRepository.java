package com.example.backend.shipping;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface ShipmentRepository extends JpaRepository<Shipment,Long>{
 Optional<Shipment> findBySellerOrderId(Long sellerOrderId);
 List<Shipment> findBySellerOrderOrderIdOrderByIdAsc(Long orderId);
 List<Shipment> findAllByOrderByCreatedAtDesc();
 long countBySellerOrderSellerIdAndStatus(Long sellerId, ShipmentStatus status);
}
