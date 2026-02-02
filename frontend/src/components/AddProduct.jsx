import { useState } from 'react';
import { createProduct } from '../api/productApi';

/**
 * AddProduct Component
 * 
 * Form to add new products to the catalog.
 * 
 * CACHING BEHAVIOR:
 * When a product is created:
 * - @CacheEvict(value = "productList", allEntries = true) runs
 * - The "all products" cache is cleared
 * - Next getAllProducts() call will hit the database
 * 
 * This ensures the product list is always fresh after adding new products.
 */
const AddProduct = ({ onProductAdded }) => {
    const [formData, setFormData] = useState({
        name: '',
        description: '',
        price: '',
        category: 'Electronics',
        stockQuantity: ''
    });
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState(null);
    const [success, setSuccess] = useState(null);

    const categories = ['Electronics', 'Clothing', 'Home', 'Books', 'Sports', 'Other'];

    const handleChange = (e) => {
        const { name, value } = e.target;
        setFormData(prev => ({
            ...prev,
            [name]: value
        }));
    };

    const handleSubmit = async (e) => {
        e.preventDefault();
        setLoading(true);
        setError(null);
        setSuccess(null);

        try {
            const productData = {
                ...formData,
                price: parseFloat(formData.price),
                stockQuantity: parseInt(formData.stockQuantity)
            };

            const result = await createProduct(productData);

            setSuccess(`Product "${result.data.name}" created successfully! (${result.responseTime}ms)`);
            setFormData({
                name: '',
                description: '',
                price: '',
                category: 'Electronics',
                stockQuantity: ''
            });

            // Notify parent to refresh data
            onProductAdded();
        } catch (err) {
            setError(err.message || 'Failed to create product');
        } finally {
            setLoading(false);
        }
    };

    return (
        <div className="add-product-container">
            <div className="section-header">
                <h2>➕ Add New Product</h2>
            </div>

            <div className="cache-note">
                <span className="note-icon">💡</span>
                <span>Adding a product evicts the cache. The next product list fetch will hit the database.</span>
            </div>

            <form onSubmit={handleSubmit} className="add-product-form">
                <div className="form-group">
                    <label htmlFor="name">Product Name</label>
                    <input
                        type="text"
                        id="name"
                        name="name"
                        value={formData.name}
                        onChange={handleChange}
                        placeholder="e.g., iPhone 16"
                        required
                    />
                </div>

                <div className="form-group">
                    <label htmlFor="description">Description</label>
                    <textarea
                        id="description"
                        name="description"
                        value={formData.description}
                        onChange={handleChange}
                        placeholder="Product description..."
                        rows="3"
                    />
                </div>

                <div className="form-row">
                    <div className="form-group">
                        <label htmlFor="price">Price ($)</label>
                        <input
                            type="number"
                            id="price"
                            name="price"
                            value={formData.price}
                            onChange={handleChange}
                            placeholder="99.99"
                            step="0.01"
                            min="0"
                            required
                        />
                    </div>

                    <div className="form-group">
                        <label htmlFor="stockQuantity">Stock Quantity</label>
                        <input
                            type="number"
                            id="stockQuantity"
                            name="stockQuantity"
                            value={formData.stockQuantity}
                            onChange={handleChange}
                            placeholder="100"
                            min="0"
                            required
                        />
                    </div>
                </div>

                <div className="form-group">
                    <label htmlFor="category">Category</label>
                    <select
                        id="category"
                        name="category"
                        value={formData.category}
                        onChange={handleChange}
                    >
                        {categories.map(cat => (
                            <option key={cat} value={cat}>{cat}</option>
                        ))}
                    </select>
                </div>

                {error && (
                    <div className="error-message">
                        ⚠️ {error}
                    </div>
                )}

                {success && (
                    <div className="success-message">
                        ✅ {success}
                    </div>
                )}

                <button
                    type="submit"
                    className="btn btn-primary btn-full"
                    disabled={loading}
                >
                    {loading ? (
                        <>
                            <span className="spinner"></span>
                            Creating...
                        </>
                    ) : (
                        'Add Product'
                    )}
                </button>
            </form>
        </div>
    );
};

export default AddProduct;
