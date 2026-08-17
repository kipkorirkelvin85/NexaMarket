package com.example.backend.finance.engine;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface FinancialSnapshotRepository extends JpaRepository<FinancialSnapshot,Long>{
 Optional<FinancialSnapshot> findBySellerOrderId(Long sellerOrderId);
 List<FinancialSnapshot> findAllByOrderByCreatedAtDesc();
}
