# Milestone 9B — Checkout Frontend

This milestone connects the validated 9A checkout backend to the Buyer browser experience.

## Included
- Buyer delivery-address management.
- `/checkout` flow from the live cart.
- Server-side checkout session preparation.
- Authoritative subtotal, shipping and total display.
- Referral attribution token handoff when it matches a cart product.
- Reservation expiry display.
- Checkout cancellation and inventory-release trigger.
- Cart button now proceeds to checkout when stock is valid.

## Deliberately deferred
- Order creation.
- Payment capture.
- Shipping-provider integrations.
- Agent commission creation/payout.

A READY checkout session proves validation and inventory reservation only. It is not yet an order or a payment.
