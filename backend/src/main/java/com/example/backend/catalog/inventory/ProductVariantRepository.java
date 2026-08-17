package com.example.backend.catalog.inventory;
import org.springframework.data.jpa.repository.JpaRepository; import java.util.*;
public interface ProductVariantRepository extends JpaRepository<ProductVariant,Long>{ List<ProductVariant> findByProductIdOrderByIdAsc(Long productId); boolean existsBySku(String sku); Optional<ProductVariant> findByIdAndProductId(Long id,Long productId); }
