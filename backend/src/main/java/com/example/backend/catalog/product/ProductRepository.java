package com.example.backend.catalog.product;
import org.springframework.data.jpa.repository.JpaRepository; import java.util.*;
public interface ProductRepository extends JpaRepository<Product,Long>{ Optional<Product> findBySlug(String slug); Optional<Product> findBySlugAndStatus(String slug,ProductStatus status); boolean existsBySlug(String slug); List<Product> findBySellerIdOrderByCreatedAtDesc(Long sellerId); List<Product> findByStatusOrderByCreatedAtDesc(ProductStatus status); List<Product> findByStatusAndCategorySlugOrderByCreatedAtDesc(ProductStatus status,String categorySlug); }
