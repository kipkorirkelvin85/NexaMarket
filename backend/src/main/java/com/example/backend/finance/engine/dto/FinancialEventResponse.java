package com.example.backend.finance.engine.dto;
import java.time.Instant;
public record FinancialEventResponse(Long id,String eventType,String note,Instant occurredAt){}
