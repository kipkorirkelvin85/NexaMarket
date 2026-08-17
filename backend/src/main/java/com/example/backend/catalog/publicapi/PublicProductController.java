package com.example.backend.catalog.publicapi;
import com.example.backend.catalog.publicapi.dto.PublicProductResponse; import org.springframework.web.bind.annotation.*; import java.util.*;
@RestController @RequestMapping("/api/v1/catalog/products")
public class PublicProductController { private final PublicProductService service; public PublicProductController(PublicProductService service){this.service=service;}
 @GetMapping public List<PublicProductResponse> list(@RequestParam(required=false) String category){return service.list(category);}
 @GetMapping("/{slug}") public PublicProductResponse one(@PathVariable String slug){return service.one(slug);}
}
