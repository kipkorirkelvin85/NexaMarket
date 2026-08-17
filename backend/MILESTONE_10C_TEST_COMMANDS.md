# Milestone 10C acceptance checks

1. Login as verified Seller.
2. `GET /api/v1/seller/shipping/zones`.
3. Set Nairobi `STANDARD_DELIVERY` to `{ "baseFee": 0, "active": true }`.
4. Login as Buyer, add an eligible Seller product and create a fresh checkout to a Nairobi address.
5. Confirm the Seller shipment group has `shippingAmount = 0` and total equals subtotal.
6. Change the Seller Nairobi fee to 450 and create a fresh checkout; confirm shipping is 450.
7. Disable that Seller rate and confirm a new checkout is rejected because the Seller does not offer that method to the zone.
8. Re-enable the rate.
9. If testing a multi-Seller cart, confirm each Seller shipment group uses that Seller's own configured fee.
