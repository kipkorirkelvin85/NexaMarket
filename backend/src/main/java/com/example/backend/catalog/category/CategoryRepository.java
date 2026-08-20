package com.example.backend.catalog.category;
import org.springframework.data.jpa.repository.JpaRepository; import org.springframework.data.domain.*; import java.util.*;
public interface CategoryRepository extends JpaRepository<Category,Long>{ Optional<Category> findBySlug(String slug); Optional<Category> findBySlugAndActiveTrue(String slug); boolean existsBySlug(String slug); List<Category> findAllByActiveTrueOrderByDisplayOrderAscNameAsc(); Page<Category> findByNameContainingIgnoreCase(String search,Pageable pageable); }
