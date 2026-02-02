# Redis Caching Demo 🚀

A full-stack application demonstrating **Redis caching** with **Spring Boot** backend and **React** frontend.

## 📋 What This Demo Shows

| Concept | How It's Demonstrated |
|---------|----------------------|
| `@Cacheable` | Product list & individual products are cached on first fetch |
| `@CachePut` | Updates refresh the cache with new data |
| `@CacheEvict` | Deletes and creates remove stale data from cache |
| Response Times | Visual indicators show cached vs database response times |

## 🏃‍♂️ Quick Start

### Prerequisites
- Java 17+
- Node.js 18+
- Redis (via Docker recommended)

### 1. Start Redis (Docker)
```bash
docker run -d -p 6379:6379 --name redis redis
```

### 2. Start Backend
```bash
cd backend
mvn spring-boot:run
```
Backend runs at: http://localhost:8080

### 3. Start Frontend
```bash
cd frontend
npm install
npm run dev
```
Frontend runs at: http://localhost:5173

## 🧪 Testing the Cache

1. **Load Products** - First load takes ~500ms (database)
2. **Load Again** - Second load takes ~5-50ms (cached!)
3. **Clear Cache** - Click "Clear Cache" button
4. **Load Again** - Back to ~500ms (cache miss)

## 📁 Project Structure

```
REDIES/
├── backend/                    # Spring Boot Application
│   ├── src/main/java/.../
│   │   ├── config/
│   │   │   ├── RedisConfig.java       # Redis cache configuration
│   │   │   └── DataSeeder.java        # Sample data
│   │   ├── controller/
│   │   │   ├── ProductController.java # Product CRUD API
│   │   │   └── CacheController.java   # Cache management API
│   │   ├── model/Product.java         # Product entity
│   │   ├── repository/...             # JPA repository
│   │   └── service/ProductService.java # Caching logic
│   └── pom.xml
│
├── frontend/                   # React Application
│   ├── src/
│   │   ├── api/productApi.js   # API service with timing
│   │   ├── components/
│   │   │   ├── ProductList.jsx # Products with cache indicators
│   │   │   ├── AddProduct.jsx  # Add product form
│   │   │   └── CacheStats.jsx  # Cache statistics
│   │   └── App.jsx             # Main layout
│   └── package.json
│
└── REDIS_CACHING_NOTES.md      # Detailed learning notes
```

## 🔗 API Endpoints

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/products` | Get all products (cached) |
| GET | `/api/products/{id}` | Get product by ID (cached) |
| POST | `/api/products` | Create product (evicts cache) |
| PUT | `/api/products/{id}` | Update product (updates cache) |
| DELETE | `/api/products/{id}` | Delete product (evicts cache) |
| GET | `/api/cache/stats` | View cache statistics |
| DELETE | `/api/cache/clear` | Clear all caches |

## 📖 Learning Resources

See `REDIS_CACHING_NOTES.md` for detailed explanations of:
- Caching concepts and why Redis
- All Spring Boot caching annotations
- Code examples with comments
- Production best practices
- Troubleshooting guide

---

Built with ❤️ using Spring Boot 3.2, Redis, React 18, and Vite
