package com.example.backend.catalog.inventory.dto;
import com.example.backend.catalog.inventory.InventoryMovementType; import java.time.Instant;
public record InventoryMovementResponse(Long id,InventoryMovementType type,int quantity,String reference,String note,Instant createdAt){}
