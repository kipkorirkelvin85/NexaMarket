package com.example.backend.catalog.publicapi;

import com.example.backend.catalog.publicapi.dto.PublicProductPageResponse;
import com.example.backend.catalog.publicapi.dto.PublicProductResponse;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/catalog/products")
public class PublicProductController {
    private final PublicProductService service;

    public PublicProductController(PublicProductService service) {
        this.service = service;
    }

    @GetMapping
    public List<PublicProductResponse> list(@RequestParam(required = false) String category) {
        return service.list(category);
    }

    @GetMapping("/page")
    public PublicProductPageResponse page(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) Boolean inStock,
            @RequestParam(defaultValue = "newest") String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size) {
        return service.page(q, category, minPrice, maxPrice, inStock, sort, page, size);
    }

    @GetMapping("/{slug}")
    public PublicProductResponse one(@PathVariable String slug) {
        return service.one(slug);
    }
}
