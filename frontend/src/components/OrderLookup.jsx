import { useState } from 'react';
import { api, formatMinor } from '../api/client.js';

export default function OrderLookup({ onError }) {
  const [orderNumber, setOrderNumber] = useState('');
  const [order, setOrder] = useState(null);

  async function lookup(event) {
    event.preventDefault();
    try {
      setOrder(await api.getOrder(orderNumber.trim()));
    } catch (err) {
      setOrder(null);
      onError(err.message);
    }
  }

  async function cancel() {
    try {
      setOrder(await api.cancelOrder(order.orderNumber));
    } catch (err) {
      onError(err.message);
    }
  }

  return (
    <section>
      <h2>Track your order</h2>
      <form onSubmit={lookup} className="row">
        <input
          placeholder="Order number, e.g. ORD-20261229-4821"
          value={orderNumber}
          onChange={(e) => setOrderNumber(e.target.value)}
          required
        />
        <button className="primary" type="submit">Find order</button>
      </form>
      {order && (
        <article className="card">
          <h3>{order.orderNumber}</h3>
          <p>Status: <strong>{order.status}</strong></p>
          <p>
            {order.shippingName} · {order.shippingAddress}, {order.shippingCity} {order.shippingPostalCode}
          </p>
          <table>
            <thead>
              <tr><th>Product</th><th>Unit price</th><th>Qty</th><th>Total</th></tr>
            </thead>
            <tbody>
              {order.items.map((item) => (
                <tr key={item.id}>
                  <td>{item.productName}</td>
                  <td>{formatMinor(item.unitPriceMinor)}</td>
                  <td>{item.quantity}</td>
                  <td>{formatMinor(item.lineTotalMinor)}</td>
                </tr>
              ))}
            </tbody>
          </table>
          <p>Subtotal {formatMinor(order.subtotalMinor)}</p>
          {order.discountMinor > 0 && (
            <p>Discount ({order.couponCode}) −{formatMinor(order.discountMinor)}</p>
          )}
          <p className="total">Total {formatMinor(order.totalMinor)}</p>
          {(order.status === 'PLACED' || order.status === 'PAID') && (
            <button onClick={cancel}>Cancel order</button>
          )}
        </article>
      )}
    </section>
  );
}
