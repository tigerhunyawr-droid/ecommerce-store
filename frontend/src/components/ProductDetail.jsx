import { useEffect, useState } from 'react';
import { api, formatMinor } from '../api/client.js';

export default function ProductDetail({ productId, onBack, onAddToCart, onError }) {
  const [product, setProduct] = useState(null);
  const [quantity, setQuantity] = useState(1);

  useEffect(() => {
    api.getProduct(productId)
      .then(setProduct)
      .catch((err) => onError(err.message));
  }, [productId]);

  if (!product) return <p>Loading product…</p>;

  return (
    <section className="detail">
      <button onClick={onBack}>← Back to shop</button>
      {product.imageUrl && <img src={product.imageUrl} alt={product.name} />}
      <h2>{product.name}</h2>
      <p className="muted">{product.category} · SKU {product.sku}</p>
      <p className="price">{formatMinor(product.priceMinor)}</p>
      <p>{product.description || 'No description yet.'}</p>
      <p className={product.stockQuantity <= 5 ? 'low-stock' : 'muted'}>
        {product.stockQuantity > 0 ? `${product.stockQuantity} in stock` : 'Out of stock'}
      </p>
      <div className="row">
        <label>
          Quantity
          <input
            type="number"
            min="1"
            max={product.stockQuantity}
            value={quantity}
            onChange={(e) => setQuantity(Math.max(1, Number(e.target.value) || 1))}
          />
        </label>
        <button
          className="primary"
          disabled={product.stockQuantity === 0}
          onClick={() => onAddToCart(product, quantity)}
        >
          Add {quantity} to cart — {formatMinor(product.priceMinor * quantity)}
        </button>
      </div>
    </section>
  );
}
