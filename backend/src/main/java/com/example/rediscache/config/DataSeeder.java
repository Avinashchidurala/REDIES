package com.example.rediscache.config;

import com.example.rediscache.model.Product;
import com.example.rediscache.repository.ProductRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

/**
 * Data Seeder
 * 
 * Populates the database with sample products on application startup.
 * This gives us data to work with immediately.
 * 
 * CommandLineRunner runs after Spring context is initialized.
 */
@Component
@Slf4j
public class DataSeeder implements CommandLineRunner {

    @Autowired
    private ProductRepository productRepository;

    @Override
    public void run(String... args) throws Exception {
        log.info("🌱 Seeding database with sample products...");

        // Only seed if database is empty
        if (productRepository.count() == 0) {
            List<Product> products = createSampleProducts();
            productRepository.saveAll(products);
            log.info("✅ Seeded {} products", products.size());
        } else {
            log.info("Database already has data, skipping seeding");
        }
    }

    private List<Product> createSampleProducts() {
        return Arrays.asList(
                // Electronics
                createProduct("iPhone 15 Pro",
                        "Apple's latest flagship smartphone with A17 Pro chip",
                        new BigDecimal("999.99"),
                        "Electronics", 50),
                createProduct("MacBook Pro 14\"",
                        "Powerful laptop with M3 Pro chip for professionals",
                        new BigDecimal("1999.99"),
                        "Electronics", 30),
                createProduct("Samsung Galaxy S24 Ultra",
                        "Android flagship with advanced AI features",
                        new BigDecimal("1199.99"),
                        "Electronics", 45),
                createProduct("Sony WH-1000XM5",
                        "Premium noise-cancelling wireless headphones",
                        new BigDecimal("349.99"),
                        "Electronics", 100),
                createProduct("iPad Air",
                        "Versatile tablet with M1 chip",
                        new BigDecimal("599.99"),
                        "Electronics", 75),

                // Clothing
                createProduct("Nike Air Max 270",
                        "Comfortable running shoes with Air cushioning",
                        new BigDecimal("150.00"),
                        "Clothing", 200),
                createProduct("Levi's 501 Original Jeans",
                        "Classic straight fit jeans",
                        new BigDecimal("79.99"),
                        "Clothing", 150),
                createProduct("North Face Puffer Jacket",
                        "Warm winter jacket with synthetic insulation",
                        new BigDecimal("299.00"),
                        "Clothing", 80),

                // Home & Kitchen
                createProduct("Dyson V15 Detect",
                        "Cordless vacuum with laser dust detection",
                        new BigDecimal("749.99"),
                        "Home", 40),
                createProduct("Instant Pot Duo 7-in-1",
                        "Multi-functional pressure cooker",
                        new BigDecimal("89.99"),
                        "Home", 120),
                createProduct("Nespresso Vertuo Next",
                        "Coffee machine with centrifusion technology",
                        new BigDecimal("179.99"),
                        "Home", 90),

                // Books
                createProduct("The Pragmatic Programmer",
                        "Classic software development book",
                        new BigDecimal("49.99"),
                        "Books", 500),
                createProduct("Clean Code",
                        "A handbook of agile software craftsmanship",
                        new BigDecimal("44.99"),
                        "Books", 400),
                createProduct("System Design Interview",
                        "An insider's guide to system design",
                        new BigDecimal("39.99"),
                        "Books", 300));
    }

    private Product createProduct(String name, String description,
            BigDecimal price, String category,
            int stockQuantity) {
        Product product = new Product();
        product.setName(name);
        product.setDescription(description);
        product.setPrice(price);
        product.setCategory(category);
        product.setStockQuantity(stockQuantity);
        return product;
    }
}
