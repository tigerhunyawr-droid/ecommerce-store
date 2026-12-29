import { useState } from 'react';
import { api, customerKey, formatMinor } from '../api/client.js';

export default function CheckoutForm({ cart, onPlaced, onError }) {
  const [shippingName, setShippingName] = useState('');
  const [shippingAddress, setShippingAddress] = useState('');
  const [shippingCity, setShippingCity] = useState('');
  const [shippingPostalCode, setShippingPostalCode] = useState('');
  const [couponCode, setCouponCode] = useState('');
  const [coupon, setCoupon] = useState(null);
  const [placing, setPlacing] = useState(false);

  async function checkCoupon() {
    if (!couponCode.trim()) return;
    try {
      const result = await api.validateCoupon(couponCode.trim(), cart.totalMinor);
      setCoupon(result);
      if (!result.valid) onError(result.message);
    } catch (err) {
      onError(err.message);
    }
  }

  async function placeOrder(event) {
    event.preventDefault();
    setPlacing(true);
    try {
      const order = await api.checkout({
        customerKey: customerKey(),
        shippingName,
        shippingAddress,
        shippingCity,
        shippingPostalCode,
        couponCode: couponCode.trim() || null
      });
      onPlaced(order);
    } catch (err) {
      onError(err.message);
    } finally {
      setPlacing(false);
    }
  }

  if (!cart || cart.items.length === 0) {
    return <p>Your cart is empty. Add something from the shop first.</p>;
  }

  const discount = coupon && coupon.valid ? coupon.discountMinor : 0;

  return (
    <section>
      <h2>Checkout</h2>
      <p className="total">
        Subtotal {formatMinor(cart.totalMinor)}
        {discount > 0 && <> · Discount −{formatMinor(discount)}</>}
        {' · '}Total {formatMinor(cart.totalMinor - discount)}
      </p>
      <form onSubmit={placeOrder}>
        <label>
          Full name
          <input value={shippingName} onChange={(e) => setShippingName(e.target.value)} required />
        </label>
        <label>
          Shipping address
          <input value={shippingAddress} onChange={(e) => setShippingAddress(e.target.value)} required />
        </label>
        <label>
          City
          <input value={shippingCity} onChange={(e) => setShippingCity(e.target.value)} required />
        </label>
        <label>
          Postal code
          <input value={shippingPostalCode} onChange={(e) => setShippingPostalCode(e.target.value)} required />
        </label>
        <label>
          Coupon code (optional)
          <input value={couponCode} onChange={(e) => { setCouponCode(e.target.value); setCoupon(null); }} />
        </label>
        {couponCode.trim() && (
          <button type="button" onClick={checkCoupon}>Apply coupon</button>
        )}
        {coupon && coupon.valid && (
          <p className="success">
            Coupon {coupon.code} applied: −{formatMinor(coupon.discountMinor)}.
            New total {formatMinor(coupon.totalAfterDiscountMinor)}.
          </p>
        )}
        {coupon && !coupon.valid && <p className="error-inline">{coupon.message}</p>}
        <button className="primary" type="submit" disabled={placing}>
          {placing ? 'Placing order…' : `Place order — ${formatMinor(cart.totalMinor - discount)}`}
        </button>
      </form>
    </section>
  );
}
