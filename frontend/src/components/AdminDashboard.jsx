import { useEffect, useState } from 'react';
import { api, formatMinor } from '../api/client.js';

const STATUSES = ['PLACED', 'PAID', 'SHIPPED', 'DELIVERED', 'CANCELLED'];

export default function AdminDashboard({ onError }) {
  const [stats, setStats] = useState(null);
  const [lowStock, setLowStock] = useState([]);
  const [orders, setOrders] = useState([]);
  const [statusFilter, setStatusFilter] = useState('');
  const [products, setProducts] = useState([]);
  const [form, setForm] = useState({
    sku: '', name: '', description: '', category: 'ELECTRONICS',
    priceMinor: '', stockQuantity: '', active: true, imageUrl: ''
  });

  async function load() {
    try {
      const [s, low, prods] = await Promise.all([
        api.stats(), api.lowStock(), api.listProducts({ size: 100 })
      ]);
      setStats(s);
      setLowStock(low);
      setProducts(prods.content);
      const params = statusFilter ? `?status=${statusFilter}&size=20` : '?size=20';
      setOrders((await api.listOrdersByAdmin(params)).content);
    } catch (err) {
      onError(err.message);
    }
  }

  useEffect(() => { load(); }, [statusFilter]);

  async function createProduct(event) {
    event.preventDefault();
    try {
      await api.createProduct({
        ...form,
        priceMinor: Number(form.priceMinor),
        stockQuantity: Number(form.stockQuantity)
      });
      setForm({
        sku: '', name: '', description: '', category: 'ELECTRONICS',
        priceMinor: '', stockQuantity: '', active: true, imageUrl: ''
      });
      load();
    } catch (err) {
      onError(err.message);
    }
  }

  async function changeStatus(orderNumber, status) {
    try {
      await api.updateOrderStatus(orderNumber, status);
      load();
    } catch (err) {
      onError(err.message);
    }
  }

  async function deleteProduct(id) {
    try {
      await api.deleteProduct(id);
      load();
    } catch (err) {
      onError(err.message);
    }
  }

  if (!stats) return <p>Loading dashboard…</p>;

  return (
    <section>
      <div className="stat-grid">
        <div className="stat"><strong>{formatMinor(stats.totalRevenueMinor)}</strong><span>Total revenue</span></div>
        <div className="stat"><strong>{stats.totalOrders}</strong><span>Orders</span></div>
        <div className="stat"><strong>{stats.totalProducts}</strong><span>Products</span></div>
        <div className="stat"><strong>{stats.lowStockProducts}</strong><span>Low-stock products</span></div>
      </div>

      <h3>Orders by status</h3>
      <p>
        {STATUSES.map((s) => `${s}: ${stats.ordersByStatus[s] || 0}`).join(' · ')}
      </p>

      <h3>Top selling</h3>
      {stats.topSelling.length === 0 && <p>No sales yet.</p>}
      <ul>
        {stats.topSelling.map((t) => (
          <li key={t.productId}>{t.productName} — {t.unitsSold} sold</li>
        ))}
      </ul>

      <h3>Low stock</h3>
      {lowStock.length === 0 && <p>Nothing is low on stock.</p>}
      <ul>
        {lowStock.map((p) => (
          <li key={p.id}>{p.name} ({p.sku}) — {p.stockQuantity} left</li>
        ))}
      </ul>

      <h3>Orders</h3>
      <select value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)}>
        <option value="">All statuses</option>
        {STATUSES.map((s) => <option key={s} value={s}>{s}</option>)}
      </select>
      <table>
        <thead>
          <tr><th>Order</th><th>Customer</th><th>Status</th><th>Total</th><th>Change status</th></tr>
        </thead>
        <tbody>
          {orders.map((o) => (
            <tr key={o.orderNumber}>
              <td>{o.orderNumber}</td>
              <td>{o.customerKey}</td>
              <td>{o.status}</td>
              <td>{formatMinor(o.totalMinor)}</td>
              <td>
                <select
                  value={o.status}
                  onChange={(e) => changeStatus(o.orderNumber, e.target.value)}
                  disabled={o.status === 'DELIVERED' || o.status === 'CANCELLED'}
                >
                  {STATUSES.map((s) => <option key={s} value={s}>{s}</option>)}
                </select>
              </td>
            </tr>
          ))}
        </tbody>
      </table>

      <h3>Add a product</h3>
      <form onSubmit={createProduct} className="form-grid">
        <input placeholder="SKU, e.g. KB-001" value={form.sku}
          onChange={(e) => setForm({ ...form, sku: e.target.value })} required />
        <input placeholder="Name" value={form.name}
          onChange={(e) => setForm({ ...form, name: e.target.value })} required />
        <input placeholder="Description" value={form.description}
          onChange={(e) => setForm({ ...form, description: e.target.value })} />
        <select value={form.category}
          onChange={(e) => setForm({ ...form, category: e.target.value })}>
          {['ELECTRONICS', 'CLOTHING', 'BOOKS', 'HOME', 'BEAUTY', 'SPORTS', 'TOYS', 'OTHER'].map((c) => (
            <option key={c} value={c}>{c}</option>
          ))}
        </select>
        <input type="number" min="0" placeholder="Price in minor units (e.g. 149950 = Rs 1,499.50)"
          value={form.priceMinor}
          onChange={(e) => setForm({ ...form, priceMinor: e.target.value })} required />
        <input type="number" min="0" placeholder="Stock quantity" value={form.stockQuantity}
          onChange={(e) => setForm({ ...form, stockQuantity: e.target.value })} required />
        <input placeholder="Image URL (optional)" value={form.imageUrl}
          onChange={(e) => setForm({ ...form, imageUrl: e.target.value })} />
        <button className="primary" type="submit">Add product</button>
      </form>

      <h3>Products</h3>
      <table>
        <thead>
          <tr><th>SKU</th><th>Name</th><th>Price</th><th>Stock</th><th>Active</th><th></th></tr>
        </thead>
        <tbody>
          {products.map((p) => (
            <tr key={p.id}>
              <td>{p.sku}</td>
              <td>{p.name}</td>
              <td>{formatMinor(p.priceMinor)}</td>
              <td>{p.stockQuantity}</td>
              <td>{p.active ? 'Yes' : 'No'}</td>
              <td><button onClick={() => deleteProduct(p.id)}>Delete</button></td>
            </tr>
          ))}
        </tbody>
      </table>
    </section>
  );
}
