import { useEffect, useState } from 'react';
import { api, customerKey, formatMinor } from '../api/client.js';
import ProductDetail from './ProductDetail.jsx';

const CATEGORIES = ['', 'ELECTRONICS', 'CLOTHING', 'BOOKS', 'HOME', 'BEAUTY', 'SPORTS', 'TOYS', 'OTHER'];

export default function ProductList({ onError, onCartChanged }) {
  const [products, setProducts] = useState([]);
  const [query, setQuery] = useState('');
  const [category, setCategory] = useState('');
  const [selectedId, setSelectedId] = useState(null);
  const [loading, setLoading] = useState(true);

  async function load() {
    setLoading(true);
    try {
      const params = { active: true };
      if (query.trim()) params.q = query.trim();
      if (category) params.category = category;
      const page = await api.listProducts(params);
      setProducts(page.content);
    } catch (err) {
      onError(err.message);
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => { load(); }, [query, category]);

  async function addToCart(product, quantity = 1) {
    try {
      await api.addToCart(customerKey(), product.id, quantity);
      onCartChanged();
    } catch (err) {
      onError(err.message);
    }
  }

  if (selectedId) {
    return (
      <ProductDetail
        productId={selectedId}
        onBack={() => setSelectedId(null)}
        onAddToCart={addToCart}
        onError={onError}
      />
    );
  }

  return (
    <section>
      <div className="filters">
        <input
          type="search"
          placeholder="Search products, e.g. keyboard"
          value={query}
          onChange={(e) => setQuery(e.target.value)}
        />
        <select value={category} onChange={(e) => setCategory(e.target.value)}>
          {CATEGORIES.map((c) => (
            <option key={c} value={c}>{c === '' ? 'All categories' : c}</option>
          ))}
        </select>
      </div>
      {loading && <p>Loading products…</p>}
      {!loading && products.length === 0 && <p>No products found. Try a different search.</p>}
      <div className="grid">
        {products.map((product) => (
          <article key={product.id} className="card">
            {product.imageUrl && <img src={product.imageUrl} alt={product.name} />}
            <h3>{product.name}</h3>
            <p className="muted">{product.category} · SKU {product.sku}</p>
            <p className="price">{formatMinor(product.priceMinor)}</p>
            <p className={product.stockQuantity <= 5 ? 'low-stock' : 'muted'}>
              {product.stockQuantity > 0 ? `${product.stockQuantity} in stock` : 'Out of stock'}
            </p>
            <div className="row">
              <button onClick={() => setSelectedId(product.id)}>Details</button>
              <button
                className="primary"
                disabled={product.stockQuantity === 0}
                onClick={() => addToCart(product)}
              >
                Add to cart
              </button>
            </div>
          </article>
        ))}
      </div>
    </section>
  );
}
