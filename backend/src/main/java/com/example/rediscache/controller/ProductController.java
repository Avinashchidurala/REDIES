package com.example.rediscache.controller;

import com.example.rediscache.model.Product;
import com.example.rediscache.service.ProductService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Product REST Controller
 * 
 * This controller exposes REST API endpoints for product operations.
 * Each endpoint calls the ProductService, which handles caching.
 * 
 * API Endpoints:
 * - GET /api/products - Get all products (cached)
 * - GET /api/products/{id} - Get product by ID (cached)
 * - POST /api/products - Create product (evicts cache)
 * - PUT /api/products/{id} - Update product (updates cache)
 * - DELETE /api/products/{id} - Delete product (evicts cache)
 * 
 * @CrossOrigin allows requests from React frontend (different port)
 */
@RestController
@RequestMapping("/api/products")
@CrossOrigin(origins = "*") // Allow React frontend to call this API
@Slf4j
public class ProductController {

    @Autowired
    private ProductService productService;

    /**
     * GET /api/products
     * 
     * Get all products from the catalog.
     * First call fetches from database, subsequent calls return cached data.
     * 
     * Response times:
     * - Cache MISS: ~500ms (database query)
     * - Cache HIT: ~5-20ms (from Redis)
     */
    @GetMapping
    public ResponseEntity<List<Product>> getAllProducts() {
        log.info("📥 GET /api/products - Fetching all products");

        long startTime = System.currentTimeMillis();
        List<Product> products = productService.getAllProducts();
        long endTime = System.currentTimeMillis();

        log.info("✅ Returned {} products in {}ms", products.size(), (endTime - startTime));

        return ResponseEntity.ok(products);
    }

    /**
     * GET /api/products/{id}
     * 
     * Get a single product by its ID.
     * Each product is cached individually.
     */
    @GetMapping("/{id}")
    public ResponseEntity<Product> getProductById(@PathVariable Long id) {
        log.info("📥 GET /api/products/{} - Fetching product", id);

        long startTime = System.currentTimeMillis();
        Product product = productService.getProductById(id);
        long endTime = System.currentTimeMillis();

        if (product != null) {
            log.info("✅ Returned product {} in {}ms", id, (endTime - startTime));
            return ResponseEntity.ok(product);
        } else {
            log.warn("⚠️ Product {} not found", id);
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * GET /api/products/category/{category}
     * 
     * Get products by category.
     * Each category query is cached separately.
     */
    @GetMapping("/category/{category}")
    public ResponseEntity<List<Product>> getProductsByCategory(@PathVariable String category) {
        log.info("📥 GET /api/products/category/{} - Fetching products", category);

        long startTime = System.currentTimeMillis();
        List<Product> products = productService.getProductsByCategory(category);
        long endTime = System.currentTimeMillis();

        log.info("✅ Returned {} products for category '{}' in {}ms",
                products.size(), category, (endTime - startTime));

        return ResponseEntity.ok(products);
    }

    /**
     * POST /api/products
     * 
     * Create a new product.
     * This evicts the "all products" cache since the list is now stale.
     */
    @PostMapping
    public ResponseEntity<Product> createProduct(@RequestBody Product product) {
        log.info("📥 POST /api/products - Creating product: {}", product.getName());

        Product createdProduct = productService.createProduct(product);

        log.info("✅ Created product with ID: {}", createdProduct.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(createdProduct);
    }

    /**
     * PUT /api/products/{id}
     * 
     * Update an existing product.
     * This updates the cache with the new product data.
     */
    @PutMapping("/{id}")
    public ResponseEntity<Product> updateProduct(
            @PathVariable Long id,
            @RequestBody Product productDetails) {
        log.info("📥 PUT /api/products/{} - Updating product", id);

        Product updatedProduct = productService.updateProduct(id, productDetails);

        if (updatedProduct != null) {
            log.info("✅ Updated product: {}", id);
            return ResponseEntity.ok(updatedProduct);
        } else {
            log.warn("⚠️ Product {} not found for update", id);
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * DELETE /api/products/{id}
     * 
     * Delete a product.
     * This evicts the product from cache.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteProduct(@PathVariable Long id) {
        log.info("📥 DELETE /api/products/{} - Deleting product", id);

        boolean deleted = productService.deleteProduct(id);

        if (deleted) {
            log.info("✅ Deleted product: {}", id);
            return ResponseEntity.noContent().build();
        } else {
            log.warn("⚠️ Product {} not found for deletion", id);
            return ResponseEntity.notFound().build();
        }
    }
}
