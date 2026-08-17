package com.example.backend.shipping;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
public interface DeliveryProofRepository extends JpaRepository<DeliveryProof,Long>{
 Optional<DeliveryProof> findByShipmentId(Long shipmentId);
}
