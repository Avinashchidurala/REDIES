package com.example.rediscache.controller;

import com.example.rediscache.service.ProductService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.CacheManager;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * Cache Controller
 * 
 * Provides endpoints to:
 * - View cache statistics
 * - Clear all caches
 * - Inspect cache contents
 */
@RestController
@RequestMapping("/api/cache")
@CrossOrigin(origins = "*")
@Slf4j
public class CacheController {

    @Autowired
    private ProductService productService;

    @Autowired
    private CacheManager cacheManager;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    /**
     * GET /api/cache/stats
     * 
     * Returns information about the cache state
     */
    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getCacheStats() {
        log.info("📊 Getting cache statistics");

        Map<String, Object> stats = new HashMap<>();

        // Get all cache names
        stats.put("cacheNames", cacheManager.getCacheNames());

        // Get all keys from Redis
        try {
            Set<String> keys = redisTemplate.keys("*");
            stats.put("totalCachedKeys", keys != null ? keys.size() : 0);
            stats.put("cachedKeys", keys);
        } catch (Exception e) {
            log.warn("Could not fetch Redis keys: {}", e.getMessage());
            stats.put("totalCachedKeys", 0);
            stats.put("cachedKeys", null);
            stats.put("redisError", e.getMessage());
        }

        // Cache configuration info
        Map<String, Object> config = new HashMap<>();
        config.put("cacheType", "Redis (Upstash Cloud)");
        config.put("ttl", "5 minutes");
        config.put("keyPrefix", "product-service::");
        stats.put("configuration", config);

        return ResponseEntity.ok(stats);
    }

    /**
     * DELETE /api/cache/clear
     * 
     * Clears all cached data.
     */
    @DeleteMapping("/clear")
    public ResponseEntity<Map<String, String>> clearCache() {
        log.info("🧹 Clearing all caches");

        productService.clearAllCaches();

        // Also clear any remaining keys in Redis
        try {
            Set<String> keys = redisTemplate.keys("*");
            if (keys != null && !keys.isEmpty()) {
                redisTemplate.delete(keys);
            }
        } catch (Exception e) {
            log.warn("Could not clear Redis keys directly: {}", e.getMessage());
        }

        Map<String, String> response = new HashMap<>();
        response.put("status", "success");
        response.put("message", "All caches cleared successfully");

        log.info("✅ All caches cleared");
        return ResponseEntity.ok(response);
    }

    /**
     * GET /api/cache/keys
     * 
     * List all keys currently in Redis cache
     */
    @GetMapping("/keys")
    public ResponseEntity<Map<String, Object>> getCacheKeys() {
        Map<String, Object> result = new HashMap<>();
        try {
            Set<String> keys = redisTemplate.keys("*");
            result.put("keys", keys);
            result.put("count", keys != null ? keys.size() : 0);
        } catch (Exception e) {
            result.put("error", e.getMessage());
            result.put("count", 0);
        }
        return ResponseEntity.ok(result);
    }
}
