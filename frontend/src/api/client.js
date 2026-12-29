// Minimal API client for the E-Commerce Store backend.
// The dev API key is the same default as the backend (change it in production).
const API_KEY = import.meta.env.VITE_API_KEY || 'store-local-2026';
const BASE = import.meta.env.VITE_API_BASE || '';

// One stable customer key per browser, kept in localStorage. The backend
// carts are server-side and keyed by this value — no login needed.
export function customerKey() {
  let key = localStorage.getItem('store-customer-key');
  if (!key) {
    key = 'customer-' + Math.random().toString(36).slice(2, 10) + Date.now().toString(36);
    localStorage.setItem('store-customer-key', key);
  }
  return key;
}

// Prices are minor units (paisa/cents). 125050 -> "Rs 1,250.50".
export function formatMinor(minor) {
  const value = (minor || 0) / 100;
  return 'Rs ' + value.toLocaleString('en-PK', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
}

async function request(path, options = {}) {
  const response = await fetch(BASE + path, {
    ...options,
    headers: {
      'Content-Type': 'application/json',
      'X-API-Key': API_KEY,
      ...(options.headers || {})
    }
  });
  if (!response.ok) {
    const body = await response.json().catch(() => ({}));
    throw new Error(body.detail || `Request failed with ${response.status}`);
  }
  if (response.status === 204) return null;
  return response.json();
}

export const api = {
  listProducts: (params = {}) => {
    const query = new URLSearchParams({ size: 50, ...params }).toString();
    return request(`/api/v1/products?${query}`);
  },
  getProduct: (id) => request(`/api/v1/products/${id}`),
  createProduct: (product) => request('/api/v1/products', { method: 'POST', body: JSON.stringify(product) }),
  updateProduct: (id, product) => request(`/api/v1/products/${id}`, { method: 'PUT', body: JSON.stringify(product) }),
  deleteProduct: (id) => request(`/api/v1/products/${id}`, { method: 'DELETE' }),
  setStock: (id, stockQuantity) =>
    request(`/api/v1/products/${id}/stock`, { method: 'PATCH', body: JSON.stringify({ stockQuantity }) }),
  getCart: (key) => request(`/api/v1/cart?customerKey=${encodeURIComponent(key)}`),
  addToCart: (key, productId, quantity) =>
    request('/api/v1/cart/items', { method: 'POST', body: JSON.stringify({ customerKey: key, productId, quantity }) }),
  updateCartItem: (itemId, quantity) =>
    request(`/api/v1/cart/items/${itemId}`, { method: 'PUT', body: JSON.stringify({ quantity }) }),
  removeCartItem: (itemId) => request(`/api/v1/cart/items/${itemId}`, { method: 'DELETE' }),
  clearCart: (key) => request(`/api/v1/cart?customerKey=${encodeURIComponent(key)}`, { method: 'DELETE' }),
  checkout: (order) => request('/api/v1/orders/checkout', { method: 'POST', body: JSON.stringify(order) }),
  getOrder: (orderNumber) => request(`/api/v1/orders/${encodeURIComponent(orderNumber)}`),
  listOrders: (customerKey) =>
    request(`/api/v1/orders?customerKey=${encodeURIComponent(customerKey)}&size=20`),
  listOrdersByAdmin: (query) => request(`/api/v1/orders${query}`),
  updateOrderStatus: (orderNumber, status) =>
    request(`/api/v1/orders/${encodeURIComponent(orderNumber)}/status`, {
      method: 'PATCH',
      body: JSON.stringify({ status })
    }),
  cancelOrder: (orderNumber) =>
    request(`/api/v1/orders/${encodeURIComponent(orderNumber)}/cancel`, { method: 'POST' }),
  validateCoupon: (code, orderTotalMinor) =>
    request('/api/v1/coupons/validate', { method: 'POST', body: JSON.stringify({ code, orderTotalMinor }) }),
  listCoupons: () => request('/api/v1/coupons'),
  createCoupon: (coupon) => request('/api/v1/coupons', { method: 'POST', body: JSON.stringify(coupon) }),
  stats: () => request('/api/v1/admin/stats'),
  lowStock: () => request('/api/v1/admin/low-stock'),
  topSelling: () => request('/api/v1/admin/top-selling')
};
