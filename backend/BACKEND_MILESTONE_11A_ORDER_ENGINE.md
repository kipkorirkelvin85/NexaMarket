# NexaMarket Milestone 11A - Order Engine Backend

Milestone 11A converts a validated READY checkout into an immutable marketplace order without capturing payment.

## Transaction boundary

- Checkout must belong to the authenticated BUYER.
- Checkout must still be READY and its reservation must not be expired.
- One checkout can create only one order. Repeating the conversion is idempotent and returns the existing order.
- Checkout becomes COMPLETED after conversion.
- The Buyer cart is cleared after order creation.
- Inventory remains reserved. It is not sold until a later payment milestone confirms payment.
- Pending-payment orders have a configurable payment window (default 30 minutes).
- Cancelling or expiring a PENDING_PAYMENT order releases the reserved inventory.

## Immutable snapshots

The order stores snapshots of:

- order number
- Buyer delivery recipient/contact/address
- subtotal, Seller shipping, total
- Seller name
- SKU/product name
- fulfilment type
- quantity, unit price, line subtotal
- Seller shipping zone and fee
- referral code and Agent code when attributed
- offered Agent commission for the attributed product

No commission is earned in 11A. The commission snapshot is only the contractual input for the later financial engine.

## API

### Buyer

- `POST /api/v1/buyer/orders` with `{ "checkoutSessionId": 1 }`
- `GET /api/v1/buyer/orders`
- `GET /api/v1/buyer/orders/{orderId}`
- `POST /api/v1/buyer/orders/{orderId}/cancel`

### Seller

- `GET /api/v1/seller/orders`
- `GET /api/v1/seller/orders/{sellerOrderId}`

Seller APIs only return the authenticated Seller's own seller-order groups.

## Statuses introduced

Order: `PENDING_PAYMENT`, `PAID`, `PROCESSING`, `COMPLETED`, `CANCELLED`, `PAYMENT_EXPIRED`, `REFUNDED`.

Seller order: `PENDING_PAYMENT`, `NEW`, `ACCEPTED`, `PROCESSING`, `READY_FOR_DISPATCH`, `SHIPPED`, `DELIVERED`, `CANCELLED`.

11A only drives the safe pre-payment states. Payment/fulfilment transitions are deliberately reserved for later milestones.

## Migration

`V14__create_order_engine.sql`
