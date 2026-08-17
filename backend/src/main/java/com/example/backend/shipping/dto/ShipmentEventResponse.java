package com.example.backend.shipping.dto;
import com.example.backend.shipping.ShipmentStatus;
import java.time.Instant;
public record ShipmentEventResponse(Long id,ShipmentStatus status,String eventType,String note,Instant occurredAt){}
