import { useEffect, useState } from 'react';
import { api, customerKey } from './api/client.js';
import ProductList from './components/ProductList.jsx';
import CartView from './components/CartView.jsx';
import CheckoutForm from './components/CheckoutForm.jsx';
import OrderLookup from './components/OrderLookup.jsx';
import AdminDashboard from './components/AdminDashboard.jsx';

const TABS = ['Shop', 'Cart', 'Checkout', 'Track Order', 'Admin'];

export default function App() {
  const [tab, setTab] = useState('Shop');
  const [error, setError] = useState('');
  const [cart, setCart] = useState(null);
  const [placedOrder, setPlacedOrder] = useState(null);

  async function refreshCart() {
    try {
      setCart(await api.getCart(customerKey()));
    } catch (err) {
      setError(err.message);
    }
  }

  useEffect(() => { refreshCart(); }, []);

  function goToCheckout() {
    setPlacedOrder(null);
    setTab('Checkout');
  }

  function onPlaced(order) {
    setPlacedOrder(order);
    refreshCart();
    setTab('Track Order');
  }

  return (
    <div className="app">
      <header>
        <h1>E-Commerce Store</h1>
        <p>Products, cart, checkout with coupons and order tracking — all prices in rupees.</p>
      </header>
      <nav>
        {TABS.map((name) => (
          <button key={name} className={tab === name ? 'active' : ''} onClick={() => setTab(name)}>
            {name}{name === 'Cart' && cart ? ` (${cart.itemCount})` : ''}
          </button>
        ))}
      </nav>
      {error && (
        <div className="error">
          {error} <button onClick={() => setError('')}>Dismiss</button>
        </div>
      )}
      {placedOrder && tab === 'Track Order' && (
        <div className="success">
          Order {placedOrder.orderNumber} placed. Use the order number below to track it.
        </div>
      )}
      <main>
        {tab === 'Shop' && (
          <ProductList onError={setError} onCartChanged={refreshCart} />
        )}
        {tab === 'Cart' && (
          <CartView cart={cart} onCartChanged={refreshCart} onCheckout={goToCheckout} onError={setError} />
        )}
        {tab === 'Checkout' && (
          <CheckoutForm cart={cart} onPlaced={onPlaced} onError={setError} />
        )}
        {tab === 'Track Order' && <OrderLookup onError={setError} />}
        {tab === 'Admin' && <AdminDashboard onError={setError} />}
      </main>
    </div>
  );
}
