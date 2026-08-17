package com.example.backend.address;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface BuyerAddressRepository extends JpaRepository<BuyerAddress, Long> {
    List<BuyerAddress> findByBuyerIdAndActiveTrueOrderByDefaultAddressDescIdAsc(Long buyerId);
    Optional<BuyerAddress> findByIdAndBuyerIdAndActiveTrue(Long id, Long buyerId);
    boolean existsByBuyerIdAndActiveTrue(Long buyerId);
}
