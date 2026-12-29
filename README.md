# E-Commerce Store

Day 9 of the [30-day portfolio challenge](https://github.com/tigerhunyawr-droid) — a production-ready e-commerce store API in Java 17 + Spring Boot 3 with a React storefront.

Sell products, keep the cart on the server, check out with a coupon, track the order from `PLACED` to `DELIVERED`, and watch it all on an admin dashboard. Every price is stored in **minor units (paisa/cents) as a `long` — never a float** — so totals are exact and rounding is explicit.

## Features

- **Products** — full CRUD with a unique SKU, category (`ELECTRONICS`, `CLOTHING`, `BOOKS`, `HOME`, `BEAUTY`, `SPORTS`, `TOYS`, `OTHER`), price in minor units, stock quantity, active/inactive flag and an image URL. Search across name, description and SKU; filter by category and active flag; paged lists with sorting.
- **Cart** — server-side cart per `customerKey` (no login; the client sends a stable customer identifier). Add, update quantity, remove, clear. Line totals and the cart total are computed on the server from stored prices, never trusted from the client. Adding more than the available stock is rejected.
- **Checkout** — one transaction: stock is re-checked and decremented, the order and its price snapshots are written, coupon usage is recorded and the cart is cleared. If any step fails, nothing is written. The order number looks like `ORD-20261229-4821`.
- **Orders** — lifecycle `PLACED -> PAID -> SHIPPED -> DELIVERED`, plus `CANCELLED` (only from `PLACED` or `PAID`). Illegal jumps are rejected with 409. Cancelling restores the stock that checkout reserved. Order lines snapshot the product name and unit price, so later price changes never rewrite history.
- **Coupons** — percentage or fixed-amount discount codes with a validity window, a usage limit and a minimum order value. Applying a coupon at checkout validates all of it; `POST /api/v1/coupons/validate` previews the discount first. A fixed discount is capped at the order total, so a total never goes below zero. Percentage discounts round half-up (10% of 105 minor units is 11, not 10).
- **Admin dashboard** — `GET /api/v1/admin/stats` returns total revenue from non-cancelled orders, order counts by status, product totals, the low-stock count and the top-selling products. `GET /api/v1/admin/low-stock` and `GET /api/v1/admin/top-selling` back the dashboard lists.
- **API-key auth** — every `/api/**` route requires a valid `X-API-Key` header, compared in constant time. No sessions, no cookies. Health and docs stay public.
- **RFC 7807 errors** — every error is a Problem Detail with `type`, `title`, `status`, `detail`, `instance`; validation errors list the offending fields.
- **Swagger UI** at `/swagger-ui.html`, health at `/actuator/health`.
- **React storefront** — product catalogue with search and category filter, product detail, cart page, checkout form with coupon check, order lookup by order number, admin dashboard with stats, product management and order status updates (see `frontend/`).

## Architecture

```
controller/   REST endpoints (Product, Cart, Order, Coupon, Admin) — thin, validation only
service/      business rules: stock checks, checkout transaction, coupon
              validation, order lifecycle, admin statistics
repository/   Spring Data JPA — product search, low stock, revenue, top sellers
model/        JPA entities: Product, Cart, CartItem, Order, OrderItem, Coupon
              + Money (pure minor-unit arithmetic, no floats)
filter/       API-key filter for /api/**
```

The backend never trusts the client for money: cart totals, discounts and order totals are all computed from stored prices, and checkout re-checks stock at order time. All DTOs are built inside the service transaction (or loaded with a fetch join) because `open-in-view` is off — see `StoreNoTransactionControllerTest`, the regression test for the lazy-loading 500s.

## Quick start

```bash
# Build and test (needs Java 17)
mvn test

# Run (H2 in-memory database)
mvn spring-boot:run
# or: java -jar target/ecommerce-store-1.0.0.jar
```

The API listens on `http://localhost:8080`. The dev API key is
`store-local-2026` — set `APP_API_KEY` to change it.

### With Docker and Postgres

```bash
docker compose up
# App on :8080, Postgres on :5432
```

### Frontend (React storefront)

```bash
cd frontend
npm install
npm run dev
# Storefront on http://localhost:5173 (proxies /api to the backend on :8080)
```

### Production

Use the `prod` profile with Postgres:

```bash
APP_API_KEY=<redacted>
DATABASE_URL=<redacted>
DATABASE_USER=ecommerce-store
DATABASE_PASSWORD=<redacted>
SPRING_PROFILES_ACTIVE=prod
java -jar target/ecommerce-store-1.0.0.jar
```

## API

All endpoints require `X-API-Key: store-local-2026` (the dev key).

### Products

```bash
# Create a product (price 149950 minor units = Rs 1,499.50)
curl -X POST http://localhost:8080/api/v1/products \
  -H "X-API-Key: store-local-2026" \
  -H "Content-Type: application/json" \
  -d '{"sku":"KB-001","name":"Mechanical Keyboard","description":"Hot-swappable mechanical keyboard","category":"ELECTRONICS","priceMinor":149950,"stockQuantity":10,"active":true,"imageUrl":"https://example.com/kb.jpg"}'

# Search, filter and page
curl "http://localhost:8080/api/v1/products?q=keyboard&category=ELECTRONICS&active=true&page=0&size=20" -H "X-API-Key: store-local-2026"

# Get, update, set stock, delete
curl http://localhost:8080/api/v1/products/1 -H "X-API-Key: store-local-2026"
curl -X PUT http://localhost:8080/api/v1/products/1 \
  -H "X-API-Key: store-local-2026" \
  -H "Content-Type: application/json" \
  -d '{"sku":"KB-001","name":"Mechanical Keyboard Pro","description":"Hot-swappable mechanical keyboard","category":"ELECTRONICS","priceMinor":199950,"stockQuantity":8,"active":true}'
curl -X PATCH http://localhost:8080/api/v1/products/1/stock \
  -H "X-API-Key: store-local-2026" \
  -H "Content-Type: application/json" \
  -d '{"stockQuantity":12}'
curl -X DELETE http://localhost:8080/api/v1/products/1 -H "X-API-Key: store-local-2026"
```

### Cart

```bash
# Add 2 keyboards to the cart of customer "cust-1" (totals are computed server-side)
curl -X POST http://localhost:8080/api/v1/cart/items \
  -H "X-API-Key: store-local-2026" \
  -H "Content-Type: application/json" \
  -d '{"customerKey":"cust-1","productId":1,"quantity":2}'

# View the cart
curl "http://localhost:8080/api/v1/cart?customerKey=cust-1" -H "X-API-Key: store-local-2026"

# Change a line quantity (item id from the cart response)
curl -X PUT http://localhost:8080/api/v1/cart/items/1 \
  -H "X-API-Key: store-local-2026" \
  -H "Content-Type: application/json" \
  -d '{"quantity":3}'

# Remove one line, or clear the whole cart
curl -X DELETE http://localhost:8080/api/v1/cart/items/1 -H "X-API-Key: store-local-2026"
curl -X DELETE "http://localhost:8080/api/v1/cart?customerKey=cust-1" -H "X-API-Key: store-local-2026"
```

### Checkout and orders

```bash
# Check out the cart (coupon code is optional)
curl -X POST http://localhost:8080/api/v1/orders/checkout \
  -H "X-API-Key: store-local-2026" \
  -H "Content-Type: application/json" \
  -d '{"customerKey":"cust-1","shippingName":"Taimoor","shippingAddress":"Street 1","shippingCity":"Lahore","shippingPostalCode":"54000","couponCode":"SAVE10"}'

# Look an order up by its number
curl http://localhost:8080/api/v1/orders/ORD-20261229-4821 -H "X-API-Key: store-local-2026"

# List orders (filter by customer or status)
curl "http://localhost:8080/api/v1/orders?customerKey=cust-1&status=PLACED" -H "X-API-Key: store-local-2026"

# Move the order forward: PLACED -> PAID -> SHIPPED -> DELIVERED
curl -X PATCH http://localhost:8080/api/v1/orders/ORD-20261229-4821/status \
  -H "X-API-Key: store-local-2026" \
  -H "Content-Type: application/json" \
  -d '{"status":"PAID"}'

# Cancel (only from PLACED or PAID; restores stock)
curl -X POST http://localhost:8080/api/v1/orders/ORD-20261229-4821/cancel -H "X-API-Key: store-local-2026"
```

### Coupons

```bash
# Create a 10% coupon, valid Dec 2026 – Jan 2027, max 100 uses
curl -X POST http://localhost:8080/api/v1/coupons \
  -H "X-API-Key: store-local-2026" \
  -H "Content-Type: application/json" \
  -d '{"code":"SAVE10","discountType":"PERCENTAGE","discountValue":10,"validFrom":"2026-12-01","validTo":"2027-01-31","usageLimit":100,"minOrderMinor":0}'

# Preview what a coupon does to an order total (100000 minor units = Rs 1,000.00)
curl -X POST http://localhost:8080/api/v1/coupons/validate \
  -H "X-API-Key: store-local-2026" \
  -H "Content-Type: application/json" \
  -d '{"code":"SAVE10","orderTotalMinor":100000}'

# List coupons, deactivate one
curl http://localhost:8080/api/v1/coupons -H "X-API-Key: store-local-2026"
curl -X PATCH http://localhost:8080/api/v1/coupons/SAVE10/active \
  -H "X-API-Key: store-local-2026" \
  -H "Content-Type: application/json" \
  -d '{"active":false}'
```

### Admin

```bash
# Dashboard stats: revenue, order counts by status, low-stock count, top sellers
curl http://localhost:8080/api/v1/admin/stats -H "X-API-Key: store-local-2026"

# Low-stock products (default threshold 5, override with ?threshold=)
curl http://localhost:8080/api/v1/admin/low-stock -H "X-API-Key: store-local-2026"

# Top-selling products
curl "http://localhost:8080/api/v1/admin/top-selling?limit=5" -H "X-API-Key: store-local-2026"
```

## Money — why minor units

A price like Rs 1,499.50 cannot be stored exactly in a `float` or `double`, so
this store keeps every amount as an integer count of minor units (`long`):
`149950` means Rs 1,499.50. `Money.lineTotal`, `Money.percentageDiscount` and
`Money.fixedDiscount` are the only places money is calculated, and they fail
loudly on overflow (`Math.multiplyExact`) instead of silently wrapping. The
frontend formats minor units back to `Rs 1,499.50` for display.

## Configuration

| Setting | Env var | Default | Notes |
| --- | --- | --- | --- |
| API key | `APP_API_KEY` | `store-local-2026` | Required in prod; send as `X-API-Key` |
| Low-stock threshold | `STORE_LOW_STOCK` | `5` | Products at or below this count as low stock |
| Port | `PORT` | `8080` | |
| Database URL (prod) | `DATABASE_URL` | `jdbc:postgresql://localhost:5432/ecommerce-store` | |
| Database user (prod) | `DATABASE_USER` | `ecommerce-store` | |
| Database password (prod) | `DATABASE_PASSWORD` | — | Required in prod |

## Tests

75 tests, all passing (`mvn test`):

- `MoneyTest` — line totals, half-up percentage rounding, fixed-discount cap, overflow and formatting.
- `ProductServiceTest` — CRUD, duplicate SKU, search, category filter, stock rules.
- `CartServiceTest` — totals, merging, stock validation on add and on update, remove, clear.
- `CouponServiceTest` — duplicate codes, percentage bounds, validity window, usage limit, minimum order, validate endpoint.
- `OrderServiceTest` — checkout totals and stock decrement, coupon math, failed-checkout rollback, status lifecycle (legal and illegal moves), cancel restores stock, price snapshots.
- `StoreControllerTest` — HTTP end to end: auth (401 without a key), validation errors as Problem Details, cart, checkout, status flow, admin stats, coupon validation.
- `StoreNoTransactionControllerTest` — regression test: order and cart reads work with `open-in-view=false` and no test transaction, so a lazy association can never 500 in production.
- `ProductRepositoryTest` — search, low-stock query, category filter.

## Author

Built by Taimoor — BS Software Engineering student, University of Central Punjab, Lahore — as Day 9 of a 30-day portfolio challenge.
