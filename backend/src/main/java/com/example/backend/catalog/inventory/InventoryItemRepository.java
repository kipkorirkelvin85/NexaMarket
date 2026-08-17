package com.example.backend.catalog.inventory;
import org.springframework.data.jpa.repository.*; import org.springframework.data.repository.query.Param; import jakarta.persistence.LockModeType; import java.util.*;
public interface InventoryItemRepository extends JpaRepository<InventoryItem,Long>{
 Optional<InventoryItem> findByVariantId(Long variantId);
 @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select i from InventoryItem i where i.variant.id=:variantId") Optional<InventoryItem> findByVariantIdForUpdate(@Param("variantId") Long variantId);
}
