package com.example.backend.catalog.media;

import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/v1/agent/promotions")
@PreAuthorize("hasRole('AGENT')")
public class AgentProductMediaController {
    private final AgentProductMediaService service;

    public AgentProductMediaController(AgentProductMediaService service) {
        this.service = service;
    }

    @GetMapping("/{productId}/media/{imageId}/download")
    public ResponseEntity<?> download(@AuthenticationPrincipal Jwt jwt, @PathVariable Long productId, @PathVariable Long imageId) {
        var media = service.download(jwt, productId, imageId);
        MediaType type;
        try { type = media.contentType() == null ? MediaType.APPLICATION_OCTET_STREAM : MediaType.parseMediaType(media.contentType()); }
        catch (IllegalArgumentException ex) { type = MediaType.APPLICATION_OCTET_STREAM; }
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(media.originalFilename() == null ? "product-image" : media.originalFilename(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .contentType(type)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(media.resource());
    }
}
