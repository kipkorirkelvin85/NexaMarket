# Milestone 8A PowerShell acceptance outline

1. Login as a BUYER and store `$buyerToken`.
2. Read the empty cart with `GET /api/v1/buyer/cart`.
3. Find the published Samsung TV variant ID from `GET /api/v1/catalog/products/{slug}`.
4. Add quantity 1 using `POST /api/v1/buyer/cart/items` with `{ "variantId": <id>, "quantity": 1 }`.
5. Add the same variant again and confirm quantities merge.
6. PATCH the item quantity.
7. Try a quantity above available stock and confirm the backend rejects it.
8. DELETE the item and confirm the cart is empty.
9. Confirm Seller/Agent tokens cannot access `/api/v1/buyer/cart` unless the same account also has BUYER role.
