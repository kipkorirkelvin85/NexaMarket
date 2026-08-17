package com.example.backend.catalog.media;

import com.example.backend.catalog.media.dto.ProductMediaResponse;
import com.example.backend.catalog.media.dto.ReorderProductMediaRequest;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
public class ProductMediaController {
    private final ProductMediaService service;

    public ProductMediaController(ProductMediaService service) {
        this.service = service;
    }

    @GetMapping("/api/v1/media/product-images/{imageId}")
    public ResponseEntity<?> view(@PathVariable Long imageId) {
        var media = service.load(imageId);
        MediaType type = safeMediaType(media.contentType());
        return ResponseEntity.ok()
                .contentType(type)
                .cacheControl(CacheControl.maxAge(java.time.Duration.ofHours(1)).cachePublic())
                .body(media.resource());
    }

    @GetMapping("/api/v1/media/product-images/{imageId}/download")
    @PreAuthorize("hasAnyRole('SELLER','ADMIN')")
    public ResponseEntity<?> download(@PathVariable Long imageId) {
        var media = service.load(imageId);
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(media.originalFilename() == null ? "product-image" : media.originalFilename(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .contentType(safeMediaType(media.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(media.resource());
    }

    @GetMapping("/api/v1/seller/products/{productId}/media")
    @PreAuthorize("hasRole('SELLER')")
    public List<ProductMediaResponse> list(@AuthenticationPrincipal Jwt jwt, @PathVariable Long productId) {
        return service.listForSeller(jwt, productId);
    }

    @PostMapping(value = "/api/v1/seller/products/{productId}/media", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('SELLER')")
    public List<ProductMediaResponse> upload(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long productId,
            @RequestPart("files") List<MultipartFile> files
    ) {
        return service.upload(jwt, productId, files);
    }

    @PostMapping("/api/v1/seller/products/{productId}/media/{imageId}/primary")
    @PreAuthorize("hasRole('SELLER')")
    public List<ProductMediaResponse> setPrimary(@AuthenticationPrincipal Jwt jwt, @PathVariable Long productId, @PathVariable Long imageId) {
        return service.setPrimary(jwt, productId, imageId);
    }

    @PutMapping("/api/v1/seller/products/{productId}/media/order")
    @PreAuthorize("hasRole('SELLER')")
    public List<ProductMediaResponse> reorder(@AuthenticationPrincipal Jwt jwt, @PathVariable Long productId, @Valid @RequestBody ReorderProductMediaRequest request) {
        return service.reorder(jwt, productId, request.imageIds());
    }

    @DeleteMapping("/api/v1/seller/products/{productId}/media/{imageId}")
    @PreAuthorize("hasRole('SELLER')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable Long productId, @PathVariable Long imageId) {
        service.delete(jwt, productId, imageId);
    }

    private MediaType safeMediaType(String value) {
        try {
            return value == null ? MediaType.APPLICATION_OCTET_STREAM : MediaType.parseMediaType(value);
        } catch (IllegalArgumentException ex) {
            return MediaType.APPLICATION_OCTET_STREAM;
        }
    }
}
