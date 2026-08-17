# NexaMarket Milestone 8A - Buyer Cart Backend Foundation

## Scope
Milestone 8A adds a persistent authenticated Buyer cart. It does not reserve inventory and does not create orders, shipping quotes, payments, or commissions.

## Business rules
- Cart APIs require the `BUYER` role.
- One persistent cart is created lazily per Buyer account.
- Cart items reference a concrete product variant/SKU.
- Products must be `ACTIVE` and variants must be active when adding/updating quantities.
- Requested quantity cannot exceed currently available stock.
- Adding an SKU already in the cart merges quantities.
- Unit price is always calculated by Spring Boot from the current variant price override or product price.
- The frontend cannot submit authoritative price or commission values.
- Cart actions do not reserve inventory. Inventory reservation begins at Checkout.
- Existing cart rows may become temporarily insufficient if stock changes later; `stockSufficient` and `availableQuantity` expose that state so Checkout can reject/repair it.
- Referral attribution remains independent of the cart and will be validated during Checkout.

## Endpoints
- `GET /api/v1/buyer/cart`
- `POST /api/v1/buyer/cart/items`
- `PATCH /api/v1/buyer/cart/items/{itemId}`
- `DELETE /api/v1/buyer/cart/items/{itemId}`
- `DELETE /api/v1/buyer/cart/items`

## Migration
`V8__create_buyer_cart.sql` creates `carts` and `cart_items`.
