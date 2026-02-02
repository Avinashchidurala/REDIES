package com.example.rediscache.repository;

import com.example.rediscache.model.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Product Repository
 * 
 * JpaRepository provides out-of-the-box CRUD operations:
 * - save(entity) - Create or Update
 * - findById(id) - Read by ID
 * - findAll() - Read all
 * - deleteById(id) - Delete by ID
 * - and many more...
 * 
 * This is the DATABASE layer - it directly queries the database.
 * The SERVICE layer adds caching ON TOP of this.
 */
@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    /**
     * Find products by category
     * Spring Data JPA generates the query automatically from method name
     */
    List<Product> findByCategory(String category);

    /**
     * Find products by name containing a search term (case-insensitive)
     */
    List<Product> findByNameContainingIgnoreCase(String name);

    /**
     * Find products within a price range
     */
    List<Product> findByPriceBetween(java.math.BigDecimal minPrice, java.math.BigDecimal maxPrice);
}
