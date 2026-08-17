package com.example.backend.catalog.inventory;
import org.springframework.data.jpa.repository.JpaRepository; import java.util.*;
public interface InventoryMovementRepository extends JpaRepository<InventoryMovement,Long>{ List<InventoryMovement> findTop50ByInventoryItemIdOrderByCreatedAtDesc(Long inventoryItemId); }
