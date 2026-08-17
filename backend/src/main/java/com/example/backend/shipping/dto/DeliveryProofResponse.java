package com.example.backend.shipping.dto;
import java.time.Instant;
public record DeliveryProofResponse(Long id,String proofType,String referenceUrl,String recipientName,String notes,Instant capturedAt){}
