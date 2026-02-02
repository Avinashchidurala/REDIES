/**
 * Product API Service
 * 
 * This service handles all API calls to the Spring Boot backend.
 * We track response times to demonstrate the difference between
 * cached (fast) and non-cached (slow) responses.
 * 
 * KEY LEARNING:
 * - First request: ~500ms (database query + simulated delay)
 * - Subsequent requests: ~5-50ms (served from Redis cache)
 */

import axios from 'axios';

// API Base URL - points to Spring Boot backend
const API_BASE_URL = 'http://localhost:9090/api';

// Create axios instance with default config
const api = axios.create({
    baseURL: API_BASE_URL,
    headers: {
        'Content-Type': 'application/json',
    },
    timeout: 10000, // 10 second timeout
});

/**
 * Wrapper function that measures response time
 * 
 * This is CRUCIAL for demonstrating caching:
 * - Shows how long each API call takes
 * - Cached responses are noticeably faster
 * - Helps visualize caching benefit
 * 
 * @param {Function} apiCall - The axios call to execute
 * @returns {Object} - { data, responseTime, fromCache }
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
            // Heuristic: if response is under 100ms, likely from cache
            fromCache: responseTime < 100,
        };
    } catch (error) {
        const endTime = performance.now();
        throw {
            message: error.response?.data?.message || error.message,
            responseTime: Math.round(endTime - startTime),
        };
    }
};

// ============================================================
// PRODUCT API METHODS
// ============================================================

/**
 * Get all products
 * 
 * First call: Cache MISS - fetches from database (~500ms)
 * Subsequent calls: Cache HIT - returns from Redis (~5-50ms)
 */
export const getAllProducts = () =>
    withTiming(() => api.get('/products'));

/**
 * Get single product by ID
 * 
 * Each product is cached individually
 * Cache key format: "products::1", "products::2", etc.
 * 
 * @param {number} id - Product ID
 */
export const getProductById = (id) =>
    withTiming(() => api.get(`/products/${id}`));

/**
 * Get products by category
 * 
 * Each category query is cached separately
 * Cache key format: "productsByCategory::Electronics"
 * 
 * @param {string} category - Category name
 */
export const getProductsByCategory = (category) =>
    withTiming(() => api.get(`/products/category/${category}`));

/**
 * Create new product
 * 
 * This operation EVICTS the cache:
 * - "productList" cache is cleared (list is now stale)
 * - Next getAllProducts() call will hit database
 * 
 * @param {Object} product - Product data to create
 */
export const createProduct = (product) =>
    withTiming(() => api.post('/products', product));

/**
 * Update existing product
 * 
 * This operation UPDATES the cache:
 * - Specific product cache is updated with new data
 * - "productList" cache is evicted
 * 
 * @param {number} id - Product ID
 * @param {Object} product - Updated product data
 */
export const updateProduct = (id, product) =>
    withTiming(() => api.put(`/products/${id}`, product));

/**
 * Delete product
 * 
 * This operation EVICTS from cache:
 * - Removes specific product from cache
 * - Clears "productList" cache
 * 
 * @param {number} id - Product ID
 */
export const deleteProduct = (id) =>
    withTiming(() => api.delete(`/products/${id}`));

// ============================================================
// CACHE API METHODS
// ============================================================

/**
 * Get cache statistics
 * 
 * Returns:
 * - List of cache names
 * - Number of cached keys
 * - All cached keys
 */
export const getCacheStats = () =>
    api.get('/cache/stats');

/**
 * Clear all caches
 * 
 * After calling this:
 * - All cached data is removed from Redis
 * - Next API calls will hit the database
 * - Response times will be slower (cache miss)
 * 
 * Use this to demonstrate:
 * 1. Click "Load Products" (fast - cached)
 * 2. Click "Clear Cache"
 * 3. Click "Load Products" again (slow - database)
 */
export const clearCache = () =>
    api.delete('/cache/clear');

/**
 * Get all cache keys
 * 
 * Useful for debugging - see what's actually in the cache
 */
export const getCacheKeys = () =>
    api.get('/cache/keys');

export default api;
