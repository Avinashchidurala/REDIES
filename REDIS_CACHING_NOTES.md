# Redis Caching with Spring Boot & React - Complete Reference Guide

> **Author**: Learning Notes for Redis Caching Implementation  
> **Last Updated**: February 2026  
> **Purpose**: Detailed reference for implementing Redis caching in real-world projects

---

## Table of Contents
1. [What is Caching?](#1-what-is-caching)
2. [Why Redis?](#2-why-redis)
3. [Real-World Use Cases](#3-real-world-use-cases)
4. [Architecture Overview](#4-architecture-overview)
5. [Spring Boot Setup](#5-spring-boot-setup)
6. [Redis Configuration](#6-redis-configuration)
7. [Caching Annotations Deep Dive](#7-caching-annotations-deep-dive)
8. [Frontend Integration](#8-frontend-integration)
9. [Cache Strategies](#9-cache-strategies)
10. [Production Best Practices](#10-production-best-practices)
11. [Troubleshooting](#11-troubleshooting)
12. [Complete Code Reference](#12-complete-code-reference)

---

## 1. What is Caching?

### Definition
Caching is **storing frequently accessed data in a fast-access storage layer** to avoid expensive operations (database queries, API calls, computations).

### How It Works
```
WITHOUT CACHE:
User Request → Server → Database Query (100-500ms) → Response

WITH CACHE:
First Request:  User → Server → Cache Miss → Database (100-500ms) → Store in Cache → Response
Next Requests:  User → Server → Cache Hit (5-20ms) → Response
```

### Benefits
| Benefit | Description |
|---------|-------------|
| **Speed** | 10-100x faster response times |
| **Reduced Load** | Fewer database connections and queries |
| **Cost Savings** | Less database scaling needed |
| **Better UX** | Faster page loads for users |

---

## 2. Why Redis?

### What is Redis?
**Redis** = **RE**mote **DI**ctionary **S**erver
- In-memory data store (RAM-based = extremely fast)
- Supports strings, hashes, lists, sets, sorted sets
- Persistence options available
- Built-in TTL (Time To Live) for automatic expiration

### Redis vs Other Cache Solutions
| Feature | Redis | Memcached | Ehcache |
|---------|-------|-----------|---------|
| Data Structures | Rich (strings, lists, sets, hashes) | Simple (key-value only) | Java objects |
| Persistence | Yes (RDB/AOF) | No | Yes |
| Clustering | Yes | Yes | Limited |
| TTL Support | Yes | Yes | Yes |
| Pub/Sub | Yes | No | No |
| Use Case | Distributed cache | Simple cache | In-process Java cache |

### When to Use Redis
✅ **Use Redis when:**
- You have multiple application instances (microservices)
- You need shared cache across servers
- You want data to survive application restarts
- You need advanced data structures

❌ **Don't use Redis when:**
- Single server application with limited data
- Simple in-memory cache is enough (use Caffeine/Ehcache)

---

## 3. Real-World Use Cases

### E-Commerce (Our Demo Scenario)
```
Problem:  Product catalog page makes 1000s of DB queries/second
Solution: Cache products in Redis with 5-minute TTL
Result:   95% requests served from cache, DB load reduced by 20x
```

### Session Management
```java
// Store user session in Redis
@Cacheable(value = "sessions", key = "#sessionId")
public UserSession getSession(String sessionId) {
    return sessionRepository.findById(sessionId);
}
```

### API Rate Limiting
```java
// Track API calls per user
public boolean isRateLimited(String userId) {
    String key = "rate:" + userId;
    Long count = redisTemplate.opsForValue().increment(key);
    if (count == 1) {
        redisTemplate.expire(key, 1, TimeUnit.MINUTES);
    }
    return count > 100; // 100 requests per minute limit
}
```

### Leaderboards (Gaming)
```java
// Sorted set for game scores
redisTemplate.opsForZSet().add("leaderboard", playerId, score);
Set<String> topPlayers = redisTemplate.opsForZSet()
    .reverseRange("leaderboard", 0, 9); // Top 10
```

### Real-Time Analytics
```java
// Count page views
redisTemplate.opsForValue().increment("pageview:" + pageId);
```

---

## 4. Architecture Overview

### System Architecture
```
┌─────────────────────────────────────────────────────────────────┐
│                         CLIENT (React)                          │
│  ┌─────────────────────────────────────────────────────────┐   │
│  │  ProductList.jsx  │  CacheStats.jsx  │  AddProduct.jsx  │   │
│  └─────────────────────────────────────────────────────────┘   │
└─────────────────────────────────────────────────────────────────┘
                              │
                              │ HTTP (REST API)
                              ▼
┌─────────────────────────────────────────────────────────────────┐
│                      SPRING BOOT SERVER                         │
│  ┌──────────────────┐  ┌──────────────────────────────────┐    │
│  │   Controller     │  │         Service Layer            │    │
│  │                  │  │  ┌────────────────────────────┐  │    │
│  │ /api/products    │──│  │ @Cacheable("products")     │  │    │
│  │ /api/cache/stats │  │  │ @CachePut, @CacheEvict     │  │    │
│  └──────────────────┘  │  └────────────────────────────┘  │    │
│                        └──────────────────────────────────┘    │
└─────────────────────────────────────────────────────────────────┘
         │                              │
         │ Check Cache First            │ On Cache Miss
         ▼                              ▼
┌─────────────────────┐       ┌─────────────────────┐
│       REDIS         │       │     DATABASE        │
│   (Cache Layer)     │◄──────│   (H2/PostgreSQL)   │
│  Port: 6379         │ Store │   Primary Storage   │
│  TTL: 5 minutes     │       │                     │
└─────────────────────┘       └─────────────────────┘
```

### Request Flow Diagram
```
GET /api/products/1

1. Controller receives request
2. Calls productService.getProductById(1)
3. @Cacheable checks Redis for key "product::1"
   
   IF CACHE HIT:
   ├── Return cached data immediately (5-20ms)
   └── Skip database query
   
   IF CACHE MISS:
   ├── Execute method (query database) (100-500ms)
   ├── Store result in Redis with key "product::1"
   └── Return data to client
```

---

## 5. Spring Boot Setup

### Maven Dependencies (pom.xml)
```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 
         https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>
    
    <parent>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-parent</artifactId>
        <version>3.2.0</version>
    </parent>
    
    <groupId>com.example</groupId>
    <artifactId>redis-cache-demo</artifactId>
    <version>1.0.0</version>
    <name>Redis Cache Demo</name>
    
    <properties>
        <java.version>17</java.version>
    </properties>
    
    <dependencies>
        <!-- Spring Boot Web -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>
        
        <!-- Spring Data JPA (Database) -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-data-jpa</artifactId>
        </dependency>
        
        <!-- Spring Data Redis (Caching) -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-data-redis</artifactId>
        </dependency>
        
        <!-- H2 Database (In-memory for demo) -->
        <dependency>
            <groupId>com.h2database</groupId>
            <artifactId>h2</artifactId>
            <scope>runtime</scope>
        </dependency>
        
        <!-- Lombok (Optional - reduces boilerplate) -->
        <dependency>
            <groupId>org.projectlombok</groupId>
            <artifactId>lombok</artifactId>
            <optional>true</optional>
        </dependency>
        
        <!-- Testing -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>
    
    <build>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
            </plugin>
        </plugins>
    </build>
</project>
```

### Understanding Each Dependency
| Dependency | Purpose |
|------------|---------|
| `spring-boot-starter-web` | REST API endpoints, HTTP handling |
| `spring-boot-starter-data-jpa` | Database ORM (Object-Relational Mapping) |
| `spring-boot-starter-data-redis` | Redis client + Spring cache integration |
| `h2` | In-memory database for development |
| `lombok` | Auto-generates getters/setters/constructors |

---

## 6. Redis Configuration

### application.properties
```properties
# ===========================================
# APPLICATION SETTINGS
# ===========================================
spring.application.name=redis-cache-demo
server.port=8080

# ===========================================
# DATABASE CONFIGURATION (H2 for demo)
# ===========================================
spring.datasource.url=jdbc:h2:mem:productdb
spring.datasource.driverClassName=org.h2.Driver
spring.datasource.username=sa
spring.datasource.password=
spring.jpa.database-platform=org.hibernate.dialect.H2Dialect
spring.jpa.hibernate.ddl-auto=create-drop
spring.h2.console.enabled=true

# ===========================================
# REDIS CONFIGURATION
# ===========================================
# Redis server host (localhost for local, or cloud URL)
spring.data.redis.host=localhost

# Redis server port (default: 6379)
spring.data.redis.port=6379

# Redis password (leave empty for local without auth)
spring.data.redis.password=

# Connection timeout in milliseconds
spring.data.redis.timeout=60000

# ===========================================
# CACHE CONFIGURATION
# ===========================================
# Enable Spring caching
spring.cache.type=redis

# Default cache TTL (Time To Live) in milliseconds
# 300000 = 5 minutes
spring.cache.redis.time-to-live=300000

# Use cache key prefix for better organization
spring.cache.redis.use-key-prefix=true
spring.cache.redis.key-prefix=demo::

# ===========================================
# CORS CONFIGURATION (for React frontend)
# ===========================================
# Allowed in controller with @CrossOrigin
```

### Cloud Configuration (Production)

For production, use cloud services like **Aiven MySQL** and **Upstash Redis**:

```properties
# ===========================================
# DATABASE CONFIGURATION (MySQL - Aiven Cloud)
# ===========================================
spring.datasource.url=jdbc:mysql://your-host.aivencloud.com:16074/defaultdb?ssl-mode=REQUIRED&useSSL=true
spring.datasource.username=avnadmin
spring.datasource.password=YOUR_PASSWORD
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver
spring.jpa.database-platform=org.hibernate.dialect.MySQLDialect
spring.jpa.hibernate.ddl-auto=update

# ===========================================
# REDIS CONFIGURATION (Upstash Cloud with SSL)
# ===========================================
spring.data.redis.host=your-host.upstash.io
spring.data.redis.port=6379
spring.data.redis.password=YOUR_REDIS_PASSWORD
spring.data.redis.ssl.enabled=true
```

**Key differences for cloud:**
- MySQL requires SSL (`ssl-mode=REQUIRED`)
- Upstash Redis uses SSL (`spring.data.redis.ssl.enabled=true`)
- Use `ddl-auto=update` instead of `create-drop` to preserve data

### RedisConfig.java - Detailed Configuration
```java
package com.example.rediscache.config;

import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import java.time.Duration;

/**
 * Redis Cache Configuration
 * 
 * This class configures how Spring Boot interacts with Redis for caching.
 * 
 * KEY CONCEPTS:
 * 1. @EnableCaching - Turns on Spring's caching infrastructure
 * 2. CacheManager - Manages all cache operations
 * 3. RedisTemplate - Low-level Redis operations (optional, for custom operations)
 * 4. Serializers - Convert Java objects to/from Redis-compatible format
 */
@Configuration
@EnableCaching  // CRITICAL: Without this, @Cacheable annotations won't work!
public class RedisConfig {
    
    /**
     * Configure the CacheManager with Redis
     * 
     * @param connectionFactory - Auto-injected by Spring from application.properties
     * @return CacheManager that uses Redis as the backend
     */
    @Bean
    public CacheManager cacheManager(RedisConnectionFactory connectionFactory) {
        
        // Default configuration for all caches
        RedisCacheConfiguration defaultConfig = RedisCacheConfiguration
            .defaultCacheConfig()
            // TTL: How long cached data lives (5 minutes here)
            .entryTtl(Duration.ofMinutes(5))
            // Prefix all keys for easy identification in Redis
            .prefixCacheNameWith("product-service::")
            // Don't cache null values (saves space)
            .disableCachingNullValues()
            // Use JSON serialization (readable in Redis CLI)
            .serializeKeysWith(
                RedisSerializationContext.SerializationPair.fromSerializer(
                    new StringRedisSerializer()
                )
            )
            .serializeValuesWith(
                RedisSerializationContext.SerializationPair.fromSerializer(
                    new GenericJackson2JsonRedisSerializer()
                )
            );
        
        return RedisCacheManager.builder(connectionFactory)
            .cacheDefaults(defaultConfig)
            // You can configure different TTLs for different caches:
            // .withCacheConfiguration("shortLivedCache", 
            //     defaultConfig.entryTtl(Duration.ofMinutes(1)))
            // .withCacheConfiguration("longLivedCache", 
            //     defaultConfig.entryTtl(Duration.ofHours(24)))
            .build();
    }
    
    /**
     * RedisTemplate for custom Redis operations
     * 
     * Use this when you need operations beyond simple caching:
     * - Direct key manipulation
     * - Pub/Sub messaging
     * - Working with Redis data structures (lists, sets, hashes)
     */
    @Bean
    public RedisTemplate<String, Object> redisTemplate(
            RedisConnectionFactory connectionFactory) {
        
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(connectionFactory);
        
        // Use String serializer for keys (human-readable)
        template.setKeySerializer(new StringRedisSerializer());
        template.setHashKeySerializer(new StringRedisSerializer());
        
        // Use JSON serializer for values (human-readable)
        template.setValueSerializer(new GenericJackson2JsonRedisSerializer());
        template.setHashValueSerializer(new GenericJackson2JsonRedisSerializer());
        
        template.afterPropertiesSet();
        return template;
    }
}
```

---

## 7. Caching Annotations Deep Dive

### The Three Main Annotations

#### @Cacheable - Read from Cache
```java
/**
 * @Cacheable - The most important caching annotation
 * 
 * BEHAVIOR:
 * 1. Before method executes, check if result exists in cache
 * 2. IF CACHE HIT: Return cached value (method never executes)
 * 3. IF CACHE MISS: Execute method, store result in cache, return result
 * 
 * WHEN TO USE:
 * - GET operations (read-only)
 * - Expensive computations
 * - Data that doesn't change frequently
 */

// Basic usage - cache by method parameter
@Cacheable(value = "products", key = "#id")
public Product getProductById(Long id) {
    // This method body ONLY runs on cache miss
    log.info("Cache MISS - Fetching from database for id: {}", id);
    simulateSlowDatabase();  // Simulate 500ms delay
    return productRepository.findById(id).orElse(null);
}

// Cache with custom key
@Cacheable(value = "products", key = "'all'")  // Static key for "get all"
public List<Product> getAllProducts() {
    log.info("Cache MISS - Fetching all products from database");
    return productRepository.findAll();
}

// Conditional caching - only cache if condition is true
@Cacheable(value = "products", key = "#id", condition = "#id > 0")
public Product getProductConditional(Long id) {
    return productRepository.findById(id).orElse(null);
}

// Unless - don't cache if result matches condition
@Cacheable(value = "products", key = "#id", unless = "#result == null")
public Product getProductUnlessNull(Long id) {
    return productRepository.findById(id).orElse(null);
}

// Complex key using SpEL (Spring Expression Language)
@Cacheable(value = "products", key = "#category + ':' + #page")
public List<Product> getProductsByCategory(String category, int page) {
    return productRepository.findByCategory(category, PageRequest.of(page, 10));
}
```

#### @CachePut - Update Cache
```java
/**
 * @CachePut - Always executes method and updates cache
 * 
 * BEHAVIOR:
 * 1. ALWAYS execute the method (never skips like @Cacheable)
 * 2. Store the result in cache
 * 
 * WHEN TO USE:
 * - UPDATE operations
 * - When you want to refresh cached data
 * - After modifying data in database
 */

@CachePut(value = "products", key = "#product.id")
public Product updateProduct(Product product) {
    log.info("Updating product and refreshing cache: {}", product.getId());
    return productRepository.save(product);
}

// Return value is what gets cached
@CachePut(value = "products", key = "#result.id")
public Product createProduct(Product product) {
    // #result refers to the return value
    log.info("Creating new product");
    return productRepository.save(product);  // Returns product with generated ID
}
```

#### @CacheEvict - Remove from Cache
```java
/**
 * @CacheEvict - Remove entries from cache
 * 
 * BEHAVIOR:
 * 1. Remove specified entry/entries from cache
 * 2. Execute method (can be before or after eviction)
 * 
 * WHEN TO USE:
 * - DELETE operations
 * - When data changes and cache should be invalidated
 * - Periodic cache cleanup
 */

// Evict single entry
@CacheEvict(value = "products", key = "#id")
public void deleteProduct(Long id) {
    log.info("Deleting product and evicting from cache: {}", id);
    productRepository.deleteById(id);
}

// Evict ALL entries in the cache
@CacheEvict(value = "products", allEntries = true)
public void clearProductCache() {
    log.info("Clearing entire products cache");
    // Method body is optional
}

// Evict before method execution (default is after)
@CacheEvict(value = "products", key = "#id", beforeInvocation = true)
public void deleteProductBeforeInvocation(Long id) {
    // Cache is cleared BEFORE this code runs
    // Useful if method might throw exception
    productRepository.deleteById(id);
}

// Evict multiple caches
@Caching(evict = {
    @CacheEvict(value = "products", key = "#id"),
    @CacheEvict(value = "productList", allEntries = true)
})
public void deleteProductFromMultipleCaches(Long id) {
    productRepository.deleteById(id);
}
```

### Cache Key Generation

#### Using SpEL (Spring Expression Language)
```java
// Method parameters
@Cacheable(value = "products", key = "#id")           // Single param
@Cacheable(value = "products", key = "#a0")           // First param (index-based)
@Cacheable(value = "products", key = "#p0")           // First param (alternative)
@Cacheable(value = "products", key = "#root.args[0]") // First argument

// Object properties
@Cacheable(value = "products", key = "#product.id")
@Cacheable(value = "products", key = "#product.category.name")

// Static values
@Cacheable(value = "products", key = "'allProducts'")

// Concatenation
@Cacheable(value = "products", key = "#category + ':' + #page")

// Method calls on parameters
@Cacheable(value = "products", key = "#name.toUpperCase()")

// Conditional concatenation
@Cacheable(value = "products", key = "#category ?: 'default'")

// Using result (only in @CachePut, @CacheEvict)
@CachePut(value = "products", key = "#result.id")
```

---

## 8. Frontend Integration

### React API Service (productApi.js)
```javascript
/**
 * Product API Service
 * 
 * This service handles all API calls to the Spring Boot backend.
 * We track response times to demonstrate caching effectiveness.
 */

import axios from 'axios';

// Base URL for the Spring Boot backend
const API_BASE_URL = 'http://localhost:8080/api';

// Create axios instance with default config
const api = axios.create({
    baseURL: API_BASE_URL,
    headers: {
        'Content-Type': 'application/json',
    },
});

/**
 * Wrapper function that measures response time
 * This helps demonstrate the difference between cached and non-cached requests
 */
const withTiming = async (apiCall) => {
    const startTime = performance.now();
    
    try {
        const response = await apiCall();
        const endTime = performance.now();
        const responseTime = Math.round(endTime - startTime);
        
        return {
            data: response.data,
            responseTime,
            fromCache: responseTime < 50, // Heuristic: <50ms likely from cache
        };
    } catch (error) {
        const endTime = performance.now();
        throw {
            ...error,
            responseTime: Math.round(endTime - startTime),
        };
    }
};

// ============ PRODUCT API METHODS ============

/**
 * Get all products
 * First call: ~100-500ms (database query)
 * Subsequent calls: ~5-20ms (from Redis cache)
 */
export const getAllProducts = () => 
    withTiming(() => api.get('/products'));

/**
 * Get single product by ID
 * @param {number} id - Product ID
 */
export const getProductById = (id) => 
    withTiming(() => api.get(`/products/${id}`));

/**
 * Create new product
 * This will evict the cache (allEntries = true)
 * @param {Object} product - Product data
 */
export const createProduct = (product) => 
    withTiming(() => api.post('/products', product));

/**
 * Update existing product
 * This will update the cache entry for this product
 * @param {number} id - Product ID
 * @param {Object} product - Updated product data
 */
export const updateProduct = (id, product) => 
    withTiming(() => api.put(`/products/${id}`, product));

/**
 * Delete product
 * This will evict the product from cache
 * @param {number} id - Product ID
 */
export const deleteProduct = (id) => 
    withTiming(() => api.delete(`/products/${id}`));

// ============ CACHE API METHODS ============

/**
 * Get cache statistics
 * Shows cache hits, misses, and other metrics
 */
export const getCacheStats = () => 
    api.get('/cache/stats');

/**
 * Clear all caches
 * After calling this, next product request will hit database
 */
export const clearCache = () => 
    api.delete('/cache/clear');

export default api;
```

### React Component - ProductList.jsx
```jsx
/**
 * ProductList Component
 * 
 * Displays products and shows response times to demonstrate caching.
 * Green badge = Fast (likely from cache)
 * Red badge = Slow (likely from database)
 */

import React, { useState, useEffect } from 'react';
import { getAllProducts, deleteProduct, clearCache } from '../api/productApi';

const ProductList = () => {
    const [products, setProducts] = useState([]);
    const [loading, setLoading] = useState(false);
    const [responseTime, setResponseTime] = useState(null);
    const [fromCache, setFromCache] = useState(false);
    const [error, setError] = useState(null);

    // Fetch products on component mount
    useEffect(() => {
        fetchProducts();
    }, []);

    const fetchProducts = async () => {
        setLoading(true);
        setError(null);
        
        try {
            const result = await getAllProducts();
            setProducts(result.data);
            setResponseTime(result.responseTime);
            setFromCache(result.fromCache);
        } catch (err) {
            setError('Failed to fetch products: ' + err.message);
        } finally {
            setLoading(false);
        }
    };

    const handleDelete = async (id) => {
        try {
            await deleteProduct(id);
            // Refresh list after deletion
            fetchProducts();
        } catch (err) {
            setError('Failed to delete product: ' + err.message);
        }
    };

    const handleClearCache = async () => {
        try {
            await clearCache();
            alert('Cache cleared! Next fetch will be from database.');
        } catch (err) {
            setError('Failed to clear cache: ' + err.message);
        }
    };

    return (
        <div className="product-list">
            <div className="header">
                <h2>Products</h2>
                
                {/* Response Time Indicator */}
                {responseTime !== null && (
                    <div className={`response-time ${fromCache ? 'fast' : 'slow'}`}>
                        Response: {responseTime}ms 
                        {fromCache ? ' ⚡ (Cached)' : ' 🗄️ (Database)'}
                    </div>
                )}
            </div>
            
            {/* Action Buttons */}
            <div className="actions">
                <button onClick={fetchProducts} disabled={loading}>
                    {loading ? 'Loading...' : 'Refresh Products'}
                </button>
                <button onClick={handleClearCache} className="danger">
                    Clear Cache
                </button>
            </div>
            
            {/* Error Display */}
            {error && <div className="error">{error}</div>}
            
            {/* Product Table */}
            <table>
                <thead>
                    <tr>
                        <th>ID</th>
                        <th>Name</th>
                        <th>Category</th>
                        <th>Price</th>
                        <th>Actions</th>
                    </tr>
                </thead>
                <tbody>
                    {products.map(product => (
                        <tr key={product.id}>
                            <td>{product.id}</td>
                            <td>{product.name}</td>
                            <td>{product.category}</td>
                            <td>${product.price.toFixed(2)}</td>
                            <td>
                                <button 
                                    onClick={() => handleDelete(product.id)}
                                    className="delete-btn"
                                >
                                    Delete
                                </button>
                            </td>
                        </tr>
                    ))}
                </tbody>
            </table>
            
            {/* Empty State */}
            {products.length === 0 && !loading && (
                <p className="empty">No products found. Add some!</p>
            )}
        </div>
    );
};

export default ProductList;
```

---

## 9. Cache Strategies

### Strategy 1: Cache-Aside (Lazy Loading)
```
This is the DEFAULT strategy with @Cacheable

Read Flow:
1. Check cache
2. If hit → return cached data
3. If miss → query database, store in cache, return data

Write Flow:
1. Update database
2. Evict/Update cache

PROS: Simple, only caches what's needed
CONS: First request is always slow (cache miss)
```

### Strategy 2: Write-Through
```
Every write goes to both database and cache simultaneously

Write Flow:
1. Write to cache AND database at the same time
2. @CachePut does this

Read Flow:
1. Always read from cache (should always have data)

PROS: Cache is always up-to-date
CONS: Every write is slower, cache may have unused data
```

### Strategy 3: Write-Behind (Write-Back)
```
Writes go to cache first, database is updated asynchronously

Write Flow:
1. Write to cache
2. Async process writes to database later

PROS: Very fast writes
CONS: Risk of data loss if cache fails before DB write
```

### Strategy 4: Refresh-Ahead
```
Proactively refresh cache before TTL expires

Implementation:
1. Track access patterns
2. Refresh popular items before expiry
3. Use @Scheduled jobs

PROS: Users never hit database
CONS: Complex to implement, may waste resources
```

### Choosing the Right Strategy
| Scenario | Recommended Strategy |
|----------|---------------------|
| Read-heavy, data rarely changes | Cache-Aside |
| Write-heavy, need consistency | Write-Through |
| Write-heavy, eventual consistency OK | Write-Behind |
| Critical data, no latency allowed | Refresh-Ahead |

---

## 10. Production Best Practices

### TTL (Time To Live) Guidelines
```java
// Short TTL (1-5 minutes) - Frequently changing data
@Cacheable(value = "stockPrices")  // Updates every minute

// Medium TTL (15-60 minutes) - Session data, user preferences
@Cacheable(value = "userPreferences")

// Long TTL (1-24 hours) - Static reference data
@Cacheable(value = "countries")

// Configure per-cache TTL:
@Bean
public CacheManager cacheManager(RedisConnectionFactory cf) {
    Map<String, RedisCacheConfiguration> configs = new HashMap<>();
    
    configs.put("quickCache", RedisCacheConfiguration.defaultCacheConfig()
        .entryTtl(Duration.ofMinutes(1)));
    
    configs.put("dailyCache", RedisCacheConfiguration.defaultCacheConfig()
        .entryTtl(Duration.ofHours(24)));
    
    return RedisCacheManager.builder(cf)
        .withInitialCacheConfigurations(configs)
        .build();
}
```

### Cache Key Best Practices
```java
// ✅ GOOD: Specific, identifiable keys
@Cacheable(value = "products", key = "#id")
@Cacheable(value = "orders", key = "'user:' + #userId + ':order:' + #orderId")

// ❌ BAD: Generic or collision-prone keys
@Cacheable(value = "data", key = "#id")  // Too generic
@Cacheable(value = "products")  // No key - method params become key

// Use cache prefixes to organize:
// product-service::products::1
// product-service::categories::electronics
```

### Error Handling
```java
@Service
public class ProductService {
    
    @Autowired
    private RedisTemplate<String, Object> redisTemplate;
    
    // Fallback when Redis is down
    public Product getProductWithFallback(Long id) {
        try {
            // Try cache first
            String key = "products::" + id;
            Product cached = (Product) redisTemplate.opsForValue().get(key);
            if (cached != null) return cached;
        } catch (RedisConnectionFailureException e) {
            log.warn("Redis unavailable, falling back to database");
        }
        
        // Fallback to database
        return productRepository.findById(id).orElse(null);
    }
}

// Or use @Recover with Spring Retry
@Retryable(value = RedisConnectionFailureException.class, 
           maxAttempts = 3, 
           backoff = @Backoff(delay = 1000))
@Cacheable("products")
public Product getProduct(Long id) {
    return productRepository.findById(id).orElse(null);
}

@Recover
public Product getProductFallback(RedisConnectionFailureException e, Long id) {
    log.error("Redis failed after retries, using DB directly");
    return productRepository.findById(id).orElse(null);
}
```

### Monitoring & Metrics
```java
// Add Actuator for Redis metrics
// pom.xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-actuator</artifactId>
</dependency>

// application.properties
management.endpoints.web.exposure.include=health,metrics,caches
management.endpoint.caches.enabled=true

// Access metrics at:
// GET /actuator/caches
// GET /actuator/metrics/cache.gets
// GET /actuator/metrics/cache.puts
```

### Security Considerations
```properties
# Always use authentication in production
spring.data.redis.password=your-strong-password

# Use SSL/TLS for cloud Redis
spring.data.redis.ssl.enabled=true

# Limit connection pool
spring.data.redis.lettuce.pool.max-active=10
spring.data.redis.lettuce.pool.max-idle=5
```

---

## 11. Troubleshooting

### Common Issues and Solutions

#### Issue 1: Cache not working
```
SYMPTOM: @Cacheable methods always hit database

SOLUTIONS:
1. Check @EnableCaching is present in configuration class
2. Ensure method is called from outside the class (not this.method())
3. Verify Redis is running: redis-cli ping

// Wrong - calling method internally bypasses proxy
public void process() {
    getProduct(1);  // Cache NOT used
}

// Right - call from another class
@Autowired
private ProductService productService;
productService.getProduct(1);  // Cache USED
```

#### Issue 2: Serialization errors
```
SYMPTOM: SerializationException when storing objects

SOLUTION: Ensure objects implement Serializable or use JSON serializer

// Option 1: Implement Serializable
@Entity
public class Product implements Serializable {
    private static final long serialVersionUID = 1L;
    // ...
}

// Option 2: Use JSON serializer in RedisConfig (preferred)
.serializeValuesWith(
    RedisSerializationContext.SerializationPair.fromSerializer(
        new GenericJackson2JsonRedisSerializer()
    )
)
```

#### Issue 3: Connection refused
```
SYMPTOM: Unable to connect to Redis

SOLUTIONS:
1. Check Redis is running: docker ps | grep redis
2. Check correct port: redis-cli -p 6379 ping
3. Check firewall allows connection
4. For Docker: use host.docker.internal instead of localhost
```

#### Issue 4: Cache not expiring
```
SYMPTOM: Old data persists beyond TTL

SOLUTIONS:
1. Verify TTL configuration in CacheManager
2. Check if using correct cache name
3. Manually inspect in Redis: redis-cli TTL "cache-key"
```

### Redis CLI Debugging Commands
```bash
# Connect to Redis
redis-cli

# Check if Redis is running
PING
# Response: PONG

# List all keys
KEYS *

# List keys matching pattern
KEYS products*

# Get value for key
GET "product-service::products::1"

# Check TTL for key (in seconds)
TTL "product-service::products::1"

# Delete specific key
DEL "product-service::products::1"

# Delete all keys matching pattern
redis-cli KEYS "products*" | xargs redis-cli DEL

# Flush all data (DANGEROUS - clears everything)
FLUSHALL

# Monitor real-time commands
MONITOR
```

---

## 12. Complete Code Reference

### Project Structure
```
REDIES/
├── backend/
│   ├── src/main/java/com/example/rediscache/
│   │   ├── RedisCacheApplication.java      # Main class
│   │   ├── config/
│   │   │   └── RedisConfig.java           # Redis configuration
│   │   ├── model/
│   │   │   └── Product.java               # Entity class
│   │   ├── repository/
│   │   │   └── ProductRepository.java     # JPA repository
│   │   ├── service/
│   │   │   └── ProductService.java        # Business logic + caching
│   │   └── controller/
│   │       ├── ProductController.java     # REST endpoints
│   │       └── CacheController.java       # Cache management
│   ├── src/main/resources/
│   │   └── application.properties         # Configuration
│   └── pom.xml                            # Dependencies
│
└── frontend/
    ├── src/
    │   ├── api/
    │   │   └── productApi.js              # API service
    │   ├── components/
    │   │   ├── ProductList.jsx            # Product display
    │   │   ├── AddProduct.jsx             # Add product form
    │   │   └── CacheStats.jsx             # Cache statistics
    │   ├── App.jsx                        # Main component
    │   ├── App.css                        # Styles
    │   └── main.jsx                       # Entry point
    ├── package.json
    └── vite.config.js
```

### Quick Start Commands
```bash
# 1. Start Redis (using Docker)
docker run -d -p 6379:6379 --name redis redis

# 2. Start Backend
cd backend
mvn spring-boot:run

# 3. Start Frontend
cd frontend
npm install
npm run dev

# 4. Open browser
# Frontend: http://localhost:5173
# Backend API: http://localhost:8080/api/products
# H2 Console: http://localhost:8080/h2-console
```

---

## Summary Cheatsheet

| Annotation | Behavior | Use Case |
|------------|----------|----------|
| `@EnableCaching` | Enables caching | Put on config class |
| `@Cacheable` | Read from cache, skip method if hit | GET operations |
| `@CachePut` | Always execute, update cache | UPDATE operations |
| `@CacheEvict` | Remove from cache | DELETE operations |
| `@Caching` | Combine multiple annotations | Complex scenarios |

| SpEL Expression | Meaning |
|-----------------|---------|
| `#id` | Parameter named 'id' |
| `#a0`, `#p0` | First parameter |
| `#result` | Method return value |
| `#root.method.name` | Method name |

---

> **Remember**: Cache is a trade-off between speed and freshness. Always consider your data's tolerance for staleness when setting TTL values!

---

*Happy Caching! 🚀*
