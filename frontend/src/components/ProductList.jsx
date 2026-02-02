import { useState, useEffect } from 'react';
import { getAllProducts, deleteProduct, getProductById } from '../api/productApi';

/**
 * ProductList Component
 * 
 * Displays the product catalog with response time indicators.
 * This is where you can visually see the caching benefit:
 * 
 * - Green badge = Fast response (likely from cache)
 * - Red badge = Slow response (likely from database)
 * 
 * KEY LEARNING:
 * Watch the response time change between first and subsequent loads!
 */
const ProductList = ({ onDataChange }) => {
    const [products, setProducts] = useState([]);
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState(null);
    const [responseTime, setResponseTime] = useState(null);
    const [fromCache, setFromCache] = useState(false);
    const [selectedProduct, setSelectedProduct] = useState(null);

    // Load products on component mount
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
            setError(err.message || 'Failed to fetch products');
        } finally {
            setLoading(false);
        }
    };

    const handleViewProduct = async (id) => {
        try {
            const result = await getProductById(id);
            setSelectedProduct({
                ...result.data,
                responseTime: result.responseTime,
                fromCache: result.fromCache
            });
        } catch (err) {
            setError(err.message || 'Failed to fetch product');
        }
    };

    const handleDelete = async (id) => {
        if (!window.confirm('Are you sure you want to delete this product?')) {
            return;
        }

        try {
            await deleteProduct(id);
            onDataChange();
            fetchProducts();
        } catch (err) {
            setError(err.message || 'Failed to delete product');
        }
    };

    const closeModal = () => {
        setSelectedProduct(null);
    };

    return (
        <div className="product-list-container">
            {/* Header with Response Time */}
            <div className="section-header">
                <h2>📦 Product Catalog</h2>

                {responseTime !== null && (
                    <div className={`response-badge ${fromCache ? 'cache-hit' : 'cache-miss'}`}>
                        <span className="response-icon">
                            {fromCache ? '⚡' : '🗄️'}
                        </span>
                        <span className="response-text">
                            {responseTime}ms
                        </span>
                        <span className="response-label">
                            {fromCache ? 'From Cache' : 'From Database'}
                        </span>
                    </div>
                )}
            </div>

            {/* Action Buttons */}
            <div className="action-bar">
                <button
                    className="btn btn-primary"
                    onClick={fetchProducts}
                    disabled={loading}
                >
                    {loading ? (
                        <>
                            <span className="spinner"></span>
                            Loading...
                        </>
                    ) : (
                        <>
                            🔄 Refresh Products
                        </>
                    )}
                </button>
                <span className="product-count">
                    {products.length} products
                </span>
            </div>

            {/* Error Message */}
            {error && (
                <div className="error-message">
                    ⚠️ {error}
                </div>
            )}

            {/* Products Grid */}
            <div className="products-grid">
                {products.map(product => (
                    <div key={product.id} className="product-card">
                        <div className="product-category">{product.category}</div>
                        <h3 className="product-name">{product.name}</h3>
                        <p className="product-description">
                            {product.description?.substring(0, 80)}
                            {product.description?.length > 80 ? '...' : ''}
                        </p>
                        <div className="product-price">
                            ${product.price?.toFixed(2)}
                        </div>
                        <div className="product-stock">
                            📦 {product.stockQuantity} in stock
                        </div>
                        <div className="product-actions">
                            <button
                                className="btn btn-small btn-secondary"
                                onClick={() => handleViewProduct(product.id)}
                            >
                                View
                            </button>
                            <button
                                className="btn btn-small btn-danger"
                                onClick={() => handleDelete(product.id)}
                            >
                                Delete
                            </button>
                        </div>
                    </div>
                ))}
            </div>

            {/* Empty State */}
            {products.length === 0 && !loading && !error && (
                <div className="empty-state">
                    <span className="empty-icon">📭</span>
                    <p>No products found. Add some products to get started!</p>
                </div>
            )}

            {/* Product Detail Modal */}
            {selectedProduct && (
                <div className="modal-overlay" onClick={closeModal}>
                    <div className="modal-content" onClick={e => e.stopPropagation()}>
                        <button className="modal-close" onClick={closeModal}>×</button>

                        <div className={`response-badge ${selectedProduct.fromCache ? 'cache-hit' : 'cache-miss'}`}>
                            <span className="response-icon">
                                {selectedProduct.fromCache ? '⚡' : '🗄️'}
                            </span>
                            <span className="response-text">
                                {selectedProduct.responseTime}ms
                            </span>
                            <span className="response-label">
                                {selectedProduct.fromCache ? 'From Cache' : 'From Database'}
                            </span>
                        </div>

                        <h2>{selectedProduct.name}</h2>
                        <span className="modal-category">{selectedProduct.category}</span>
                        <p className="modal-description">{selectedProduct.description}</p>

                        <div className="modal-details">
                            <div className="detail-item">
                                <span className="detail-label">Price</span>
                                <span className="detail-value">${selectedProduct.price?.toFixed(2)}</span>
                            </div>
                            <div className="detail-item">
                                <span className="detail-label">Stock</span>
                                <span className="detail-value">{selectedProduct.stockQuantity} units</span>
                            </div>
                            <div className="detail-item">
                                <span className="detail-label">Product ID</span>
                                <span className="detail-value">#{selectedProduct.id}</span>
                            </div>
                        </div>

                        <p className="cache-info">
                            💡 <strong>Tip:</strong> Click "View" on this product again.
                            It will be faster because it's now cached!
                        </p>
                    </div>
                </div>
            )}
        </div>
    );
};

export default ProductList;
