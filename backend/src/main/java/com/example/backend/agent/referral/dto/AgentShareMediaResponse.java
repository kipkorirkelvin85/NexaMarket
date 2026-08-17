package com.example.backend.agent.referral.dto;

public record AgentShareMediaResponse(
        Long imageId,
        String imageUrl,
        String originalFilename,
        boolean primaryImage,
        boolean downloadable
) {}
