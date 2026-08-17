# NexaMarket Milestone 11B - Buyer & Seller Order Frontend

Milestone 11B exposes the validated 11A Order Engine in the Next.js application.

## Buyer
- READY checkout can create a PENDING_PAYMENT order.
- Successful order creation clears/refetches the cart and redirects to the order detail page.
- `/buyer/orders` lists the authenticated Buyer's orders.
- `/buyer/orders/{id}` shows immutable item, Seller shipment, shipping, address and total snapshots.
- PENDING_PAYMENT orders can be cancelled from the Buyer UI.
- Payment is explicitly deferred to the later payment milestone.

## Seller
- `/seller/orders` lists only Seller-order views returned by the authenticated Seller endpoint.
- `/seller/orders/{sellerOrderId}` shows the Seller's items, Buyer delivery snapshot, fulfilment method, shipping zone and Seller total.
- The UI warns Sellers not to dispatch while payment remains pending.
- No Seller fulfilment status mutations are introduced yet.

## Navigation
- Buyer account menu includes My orders.
- Seller account menu includes Seller orders.
- Seller dashboard navigation now routes Orders to `/seller/orders`.

## Compatibility
- Includes the Milestone 10C frontend baseline.
- Preserves the fixed Seller `Make free` action so free delivery is persisted immediately.
