package com.example.backend.catalog.product;
import org.springframework.data.jpa.repository.JpaRepository; import java.util.*;
public interface ProductAttributeValueRepository extends JpaRepository<ProductAttributeValue,Long>{ List<ProductAttributeValue> findByProductId(Long productId); void deleteByProductId(Long productId); }
