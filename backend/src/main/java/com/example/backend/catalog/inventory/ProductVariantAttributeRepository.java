package com.example.backend.catalog.inventory;
import org.springframework.data.jpa.repository.JpaRepository; import java.util.*;
public interface ProductVariantAttributeRepository extends JpaRepository<ProductVariantAttribute,Long>{ List<ProductVariantAttribute> findByVariantId(Long variantId); void deleteByVariantId(Long variantId); }
