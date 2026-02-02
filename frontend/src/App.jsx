import { useState, useEffect } from 'react';
import ProductList from './components/ProductList';
import AddProduct from './components/AddProduct';
import CacheStats from './components/CacheStats';
import './App.css';

/**
 * Main Application Component
 * 
 * This is the root component that orchestrates:
 * - Product List display
 * - Add Product form
 * - Cache Statistics panel
 * 
 * The key learning here is observing response times:
 * - First load: SLOW (database query ~500ms)
 * - Subsequent loads: FAST (Redis cache ~5-50ms)
 * - After cache clear: SLOW again (cache miss)
 */
function App() {
    const [refreshKey, setRefreshKey] = useState(0);

    // Trigger refresh of all components
    const handleDataChange = () => {
        setRefreshKey(prev => prev + 1);
    };

    return (
        <div className="app">
            {/* Header */}
            <header className="app-header">
                <div className="header-content">
                    <h1>
                        <span className="redis-icon">⚡</span>
                        Redis Cache Demo
                    </h1>
                    <p className="subtitle">
                        Product Catalog with Spring Boot + Redis Caching
                    </p>
                </div>
            </header>

            {/* Main Content */}
            <main className="app-main">
                {/* Instructions Panel */}
                <section className="instructions-panel">
                    <h2>🎯 How to Test Caching</h2>
                    <div className="steps-grid">
                        <div className="step">
                            <span className="step-number">1</span>
                            <div className="step-content">
                                <h3>Load Products</h3>
                                <p>Click "Refresh" - notice the response time (~500ms)</p>
                            </div>
                        </div>
                        <div className="step">
                            <span className="step-number">2</span>
                            <div className="step-content">
                                <h3>Load Again</h3>
                                <p>Click "Refresh" again - much faster (~5-50ms)!</p>
                            </div>
                        </div>
                        <div className="step">
                            <span className="step-number">3</span>
                            <div className="step-content">
                                <h3>Clear Cache</h3>
                                <p>Click "Clear Cache" to remove cached data</p>
                            </div>
                        </div>
                        <div className="step">
                            <span className="step-number">4</span>
                            <div className="step-content">
                                <h3>Load Again</h3>
                                <p>Click "Refresh" - slow again (cache miss)</p>
                            </div>
                        </div>
                    </div>
                </section>

                {/* Two Column Layout */}
                <div className="content-grid">
                    {/* Left Column - Products */}
                    <div className="main-column">
                        <ProductList key={`products-${refreshKey}`} onDataChange={handleDataChange} />
                    </div>

                    {/* Right Column - Add Product & Cache Stats */}
                    <div className="side-column">
                        <AddProduct onProductAdded={handleDataChange} />
                        <CacheStats key={`stats-${refreshKey}`} onCacheCleared={handleDataChange} />
                    </div>
                </div>
            </main>

            {/* Footer */}
            <footer className="app-footer">
                <p>
                    Built with ❤️ using Spring Boot, Redis, and React
                </p>
                <p className="tech-stack">
                    <span>Spring Boot 3.2</span>
                    <span>•</span>
                    <span>Redis</span>
                    <span>•</span>
                    <span>React 18</span>
                    <span>•</span>
                    <span>Vite</span>
                </p>
            </footer>
        </div>
    );
}

export default App;
