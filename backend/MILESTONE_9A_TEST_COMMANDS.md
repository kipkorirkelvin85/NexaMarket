# Milestone 9A PowerShell acceptance outline

1. Login as Buyer and add the Samsung TV SKU to cart.
2. Create a Buyer address using `POST /api/v1/buyer/addresses`.
3. Create checkout with a unique idempotency key and optional referral attribution token.
4. Confirm subtotal is server-calculated, shipping is added, and status is `READY`.
5. Inspect Seller inventory and confirm reserved quantity increases while on-hand quantity does not change.
6. Re-send the same idempotency key and confirm the same checkout session is returned rather than reserving twice.
7. Cancel the checkout and confirm reservation is released.
8. Test invalid/expired/mismatched attribution tokens are rejected.
9. Confirm no order/payment/commission is created by this milestone.
