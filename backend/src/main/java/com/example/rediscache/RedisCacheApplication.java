package com.example.rediscache;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Main Application Class
 * 
 * This is the entry point for the Spring Boot application.
 * @SpringBootApplication combines:
 * - @Configuration: Allows using this class for bean definitions
 * - @EnableAutoConfiguration: Auto-configures based on classpath
 * - @ComponentScan: Scans for components in this package and sub-packages
 */
@SpringBootApplication
public class RedisCacheApplication {

    public static void main(String[] args) {
        SpringApplication.run(RedisCacheApplication.class, args);
        System.out.println("\n========================================");
        System.out.println("  Redis Cache Demo Application Started!");
        System.out.println("  API: http://localhost:8080/api/products");
        System.out.println("  H2 Console: http://localhost:8080/h2-console");
        System.out.println("========================================\n");
    }
}
