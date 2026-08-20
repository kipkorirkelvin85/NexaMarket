package com.example.backend.catalog.governance;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ProductModerationEventRepository extends JpaRepository<ProductModerationEvent, Long> {
    List<ProductModerationEvent> findByProductIdOrderByCreatedAtDescIdDesc(Long productId);
}
