import { useEffect, useState } from 'react';
import { api, customerKey, formatMinor } from '../api/client.js';

export default function CartView({ cart, onCartChanged, onCheckout, onError }) {
  const [busy, setBusy] = useState(false);

  async function changeQuantity(item, quantity) {
    setBusy(true);
    try {
      await api.updateCartItem(item.id, quantity);
      onCartChanged();
    } catch (err) {
      onError(err.message);
    } finally {
      setBusy(false);
    }
  }

  async function remove(item) {
    setBusy(true);
    try {
      await api.removeCartItem(item.id);
      onCartChanged();
    } catch (err) {
      onError(err.message);
    } finally {
      setBusy(false);
    }
  }

  async function clear() {
    setBusy(true);
    try {
      await api.clearCart(customerKey());
      onCartChanged();
    } catch (err) {
      onError(err.message);
    } finally {
      setBusy(false);
    }
  }

  useEffect(() => { onCartChanged(); }, []);

  if (!cart || cart.items.length === 0) {
    return <p>Your cart is empty. Add something from the shop first.</p>;
  }

  return (
    <section>
      <table>
        <thead>
          <tr>
            <th>Product</th>
            <th>Unit price</th>
            <th>Quantity</th>
            <th>Line total</th>
            <th></th>
          </tr>
        </thead>
        <tbody>
          {cart.items.map((item) => (
            <tr key={item.id}>
              <td>{item.productName}</td>
              <td>{formatMinor(item.unitPriceMinor)}</td>
              <td>
                <input
                  type="number"
                  min="1"
                  value={item.quantity}
                  disabled={busy}
                  onChange={(e) => changeQuantity(item, Math.max(1, Number(e.target.value) || 1))}
                />
              </td>
              <td>{formatMinor(item.lineTotalMinor)}</td>
              <td><button disabled={busy} onClick={() => remove(item)}>Remove</button></td>
            </tr>
          ))}
        </tbody>
      </table>
      <p className="total">Cart total: {formatMinor(cart.totalMinor)}</p>
      <div className="row">
        <button disabled={busy} onClick={clear}>Clear cart</button>
        <button className="primary" disabled={busy} onClick={onCheckout}>Checkout</button>
      </div>
    </section>
  );
}
