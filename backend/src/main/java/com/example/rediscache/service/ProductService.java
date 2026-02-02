package com.example.rediscache.service;

import com.example.rediscache.model.Product;
import com.example.rediscache.repository.ProductRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * Product Service
 * 
 * THIS IS THE HEART OF CACHING!
 * 
 * This service demonstrates all three main caching annotations:
 * 
 * 1. @Cacheable - Check cache first, execute method only on cache miss
 * Use for: GET operations (read-only)
 * 
 * 2. @CachePut - Always execute method, then update cache with result
 * Use for: UPDATE operations (when you want to refresh cache)
 * 
 * 3. @CacheEvict - Remove entry/entries from cache
 * Use for: DELETE operations, or when data changes elsewhere
 * 
 * CACHE NAMES:
 * - "products" - Cache for individual products (by ID)
 * - "productList" - Cache for list of all products
 */
@Service
@Slf4j // Lombok annotation for logging
public class ProductService {

    @Autowired
    private ProductRepository productRepository;

    // ============================================================
    // GET OPERATIONS - Using @Cacheable
    // ============================================================

    /**
     * Get all products
     * 
     * @Cacheable - First checks if data exists in "productList" cache
     *            - CACHE HIT: Returns cached data immediately (fast!)
     *            - CACHE MISS: Executes method, stores result in cache, returns
     *            data
     * 
     *            key = "'all'" - Uses static string "all" as cache key
     *            This means all calls to this method share the same cache entry
     */
    @Cacheable(value = "productList", key = "'all'")
    public List<Product> getAllProducts() {
        log.info("🗄️ CACHE MISS - Fetching ALL products from DATABASE");

        // Simulate slow database query
        simulateSlowDatabase();

        return productRepository.findAll();
    }

    /**
     * Get product by ID
     * 
     * @Cacheable with dynamic key - Each product ID gets its own cache entry
     * 
     *            key = "#id" - Uses the 'id' parameter as cache key
     *            Cache entries: "products::1", "products::2", etc.
     * 
     *            unless = "#result == null" - Don't cache if result is null
     *            This prevents caching failed lookups
     */
    @Cacheable(value = "products", key = "#id", unless = "#result == null")
    public Product getProductById(Long id) {
        log.info("🗄️ CACHE MISS - Fetching product {} from DATABASE", id);

        // Simulate slow database query
        simulateSlowDatabase();

        return productRepository.findById(id).orElse(null);
    }

    /**
     * Get products by category
     * 
     * Each category gets its own cache entry
     * Cache entries: "productsByCategory::Electronics",
     * "productsByCategory::Clothing"
     */
    @Cacheable(value = "productsByCategory", key = "#category")
    public List<Product> getProductsByCategory(String category) {
        log.info("🗄️ CACHE MISS - Fetching products for category '{}' from DATABASE", category);

        simulateSlowDatabase();

        return productRepository.findByCategory(category);
    }

    // ============================================================
    // CREATE OPERATION - Using @CacheEvict
    // ============================================================

    /**
     * Create a new product
     * 
     * @Caching allows combining multiple cache operations
     * 
     *          On create, we need to:
     *          1. Save to database
     *          2. Evict the "all products" cache (it's now stale)
     * 
     *          allEntries = true - Clears ALL entries in "productList" cache
     */
    @Caching(evict = {
            @CacheEvict(value = "productList", allEntries = true),
            @CacheEvict(value = "productsByCategory", allEntries = true)
    })
    public Product createProduct(Product product) {
        log.info("➕ CREATING product and EVICTING caches");

        Product savedProduct = productRepository.save(product);
        log.info("✅ Created product with ID: {}", savedProduct.getId());

        return savedProduct;
    }

    // ============================================================
    // UPDATE OPERATION - Using @CachePut
    // ============================================================

    /**
     * Update an existing product
     * 
     * @CachePut - ALWAYS executes the method, then UPDATES the cache
     *           Unlike @Cacheable, the method body always runs
     * 
     *           After update:
     *           - The specific product cache is updated with new data
     *           - The product list cache is evicted (it's now stale)
     * 
     *           key = "#id" - Updates cache entry for this specific product
     */
    @Caching(put = { @CachePut(value = "products", key = "#id") }, evict = {
            @CacheEvict(value = "productList", allEntries = true),
            @CacheEvict(value = "productsByCategory", allEntries = true)
    })
    public Product updateProduct(Long id, Product productDetails) {
        log.info("📝 UPDATING product {} and REFRESHING cache", id);

        Optional<Product> existingProduct = productRepository.findById(id);

        if (existingProduct.isPresent()) {
            Product product = existingProduct.get();
            product.setName(productDetails.getName());
            product.setDescription(productDetails.getDescription());
            product.setPrice(productDetails.getPrice());
            product.setCategory(productDetails.getCategory());
            product.setStockQuantity(productDetails.getStockQuantity());

            Product updatedProduct = productRepository.save(product);
            log.info("✅ Updated product: {}", updatedProduct.getId());

            return updatedProduct;
        }

        return null;
    }

    // ============================================================
    // DELETE OPERATION - Using @CacheEvict
    // ============================================================

    /**
     * Delete a product
     * 
     * @CacheEvict - Removes the entry from cache
     * 
     *             On delete:
     *             1. Evict this specific product from "products" cache
     *             2. Evict the "productList" cache (it's now stale)
     * 
     *             beforeInvocation = false (default) - Cache is evicted AFTER
     *             method executes
     *             If method throws exception, cache is NOT evicted
     */
    @Caching(evict = {
            @CacheEvict(value = "products", key = "#id"),
            @CacheEvict(value = "productList", allEntries = true),
            @CacheEvict(value = "productsByCategory", allEntries = true)
    })
    public boolean deleteProduct(Long id) {
        log.info("🗑️ DELETING product {} and EVICTING from cache", id);

        if (productRepository.existsById(id)) {
            productRepository.deleteById(id);
            log.info("✅ Deleted product: {}", id);
            return true;
        }

        log.warn("⚠️ Product {} not found", id);
        return false;
    }

    // ============================================================
    // CACHE MANAGEMENT
    // ============================================================

    /**
     * Clear all caches
     * 
     * allEntries = true - Clears ALL entries in each cache
     * Useful for:
     * - Manual cache refresh
     * - Testing cache behavior
     * - Emergency cache clear
     */
    @Caching(evict = {
            @CacheEvict(value = "products", allEntries = true),
            @CacheEvict(value = "productList", allEntries = true),
            @CacheEvict(value = "productsByCategory", allEntries = true)
    })
    public void clearAllCaches() {
        log.info("🧹 CLEARING ALL CACHES");
    }

    // ============================================================
    // HELPER METHODS
    // ============================================================

    /**
     * Simulate a slow database query
     * 
     * In real applications, database queries can take 100-500ms
     * This helps demonstrate the caching benefit:
     * - First request (cache miss): ~500ms
     * - Subsequent requests (cache hit): ~5-20ms
     */
    private void simulateSlowDatabase() {
        try {
            // Simulate 500ms delay
            Thread.sleep(500);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
