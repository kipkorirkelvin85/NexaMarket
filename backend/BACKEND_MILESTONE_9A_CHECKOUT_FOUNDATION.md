# NexaMarket Milestone 9A — Checkout Backend Foundation

Adds Buyer addresses and checkout sessions on top of the validated Cart, Inventory and Referral foundations.

## Scope
- Buyer-owned delivery addresses.
- Server-authoritative cart revalidation and price snapshots.
- Configurable development shipping quote foundation by fulfillment type, charged once per seller using that seller's highest applicable rate.
- `LEAD_CONTACT_SELLER` products are blocked from direct checkout.
- Optional referral attribution token validation against the product actually present in the cart.
- SKU-level inventory reservations with 15-minute default expiry.
- Scheduled reservation expiry/release and explicit Buyer cancellation.
- Idempotency key protection against accidental duplicate checkout creation.
- Checkout contains price/address/referral snapshots but creates no Order and captures no Payment.
- No Agent commission is earned at checkout creation.

## Endpoints
- `GET /api/v1/buyer/addresses`
- `POST /api/v1/buyer/addresses`
- `PATCH /api/v1/buyer/addresses/{id}`
- `DELETE /api/v1/buyer/addresses/{id}`
- `POST /api/v1/buyer/checkout/sessions`
- `GET /api/v1/buyer/checkout/sessions/{id}`
- `POST /api/v1/buyer/checkout/sessions/{id}/cancel`

Shipping rates in this milestone are development placeholders configured through environment variables. The dedicated Shipping phase will replace them with provider/route-aware quoting.
