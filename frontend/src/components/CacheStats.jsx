import { useState, useEffect } from 'react';
import { getCacheStats, clearCache } from '../api/productApi';

/**
 * CacheStats Component
 * 
 * Displays Redis cache statistics and provides cache management.
 * 
 * KEY FEATURES:
 * - Shows all cache names currently in use
 * - Lists cached keys (what's actually stored in Redis)
 * - Clear cache button to reset and demonstrate cache miss behavior
 * 
 * USE THIS TO:
 * 1. See what data is currently cached
 * 2. Clear the cache to demonstrate the speed difference
 * 3. Understand cache key naming patterns
 */
const CacheStats = ({ onCacheCleared }) => {
    const [stats, setStats] = useState(null);
    const [loading, setLoading] = useState(false);
    const [clearing, setClearing] = useState(false);
    const [error, setError] = useState(null);
    const [success, setSuccess] = useState(null);

    // Load stats on mount
    useEffect(() => {
        fetchStats();
    }, []);

    const fetchStats = async () => {
        setLoading(true);
        setError(null);

        try {
            const response = await getCacheStats();
            setStats(response.data);
        } catch (err) {
            setError('Failed to fetch cache stats. Is Redis running?');
        } finally {
            setLoading(false);
        }
    };

    const handleClearCache = async () => {
        if (!window.confirm('Clear all cached data? Next requests will hit the database.')) {
            return;
        }

        setClearing(true);
        setError(null);
        setSuccess(null);

        try {
            await clearCache();
            setSuccess('Cache cleared successfully!');
            fetchStats();
            onCacheCleared();

            // Clear success message after 3 seconds
            setTimeout(() => setSuccess(null), 3000);
        } catch (err) {
            setError('Failed to clear cache');
        } finally {
            setClearing(false);
        }
    };

    return (
        <div className="cache-stats-container">
            <div className="section-header">
                <h2>📊 Cache Statistics</h2>
                <button
                    className="btn btn-small btn-secondary"
                    onClick={fetchStats}
                    disabled={loading}
                >
                    🔄
                </button>
            </div>

            {loading && (
                <div className="loading-state">
                    <span className="spinner"></span>
                    Loading cache stats...
                </div>
            )}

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

            {stats && !loading && (
                <>
                    {/* Cache Configuration */}
                    <div className="stats-section">
                        <h3>Configuration</h3>
                        <div className="stats-grid">
                            <div className="stat-item">
                                <span className="stat-label">Cache Type</span>
                                <span className="stat-value">{stats.configuration?.cacheType || 'Redis'}</span>
                            </div>
                            <div className="stat-item">
                                <span className="stat-label">TTL</span>
                                <span className="stat-value">{stats.configuration?.ttl || '5 minutes'}</span>
                            </div>
                        </div>
                    </div>

                    {/* Cached Keys */}
                    <div className="stats-section">
                        <h3>Cached Keys ({stats.totalCachedKeys || 0})</h3>
                        {stats.cachedKeys && stats.cachedKeys.length > 0 ? (
                            <ul className="cache-keys-list">
                                {stats.cachedKeys.map((key, index) => (
                                    <li key={index} className="cache-key">
                                        <span className="key-icon">🔑</span>
                                        <code>{key}</code>
                                    </li>
                                ))}
                            </ul>
                        ) : (
                            <p className="empty-cache">
                                Cache is empty. Load products to populate the cache.
                            </p>
                        )}
                    </div>

                    {/* Clear Cache Button */}
                    <div className="cache-actions">
                        <button
                            className="btn btn-danger btn-full"
                            onClick={handleClearCache}
                            disabled={clearing}
                        >
                            {clearing ? (
                                <>
                                    <span className="spinner"></span>
                                    Clearing...
                                </>
                            ) : (
                                <>
                                    🗑️ Clear All Cache
                                </>
                            )}
                        </button>
                        <p className="cache-hint">
                            Clear the cache, then refresh products to see the speed difference!
                        </p>
                    </div>
                </>
            )}

            {/* Cache Flow Explanation */}
            <div className="cache-explanation">
                <h3>How It Works</h3>
                <div className="flow-diagram">
                    <div className="flow-step">
                        <span className="flow-icon">📥</span>
                        <span>Request</span>
                    </div>
                    <span className="flow-arrow">→</span>
                    <div className="flow-step">
                        <span className="flow-icon">🔍</span>
                        <span>Check Cache</span>
                    </div>
                    <span className="flow-arrow">→</span>
                    <div className="flow-step highlight-hit">
                        <span className="flow-icon">⚡</span>
                        <span>Hit: Fast!</span>
                    </div>
                    <div className="flow-step highlight-miss">
                        <span className="flow-icon">🗄️</span>
                        <span>Miss: DB</span>
                    </div>
                </div>
            </div>
        </div>
    );
};

export default CacheStats;
