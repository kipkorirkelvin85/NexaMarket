# NexaMarket Milestone 10C - Seller Shipping Configuration & Free Delivery

Milestone 10C corrects shipping-rate ownership for the multi-seller marketplace.

## Business rule

NexaMarket/Admin defines the marketplace-supported delivery zones and default rate templates. Each verified Seller owns the delivery fee actually charged for their shipment group.

A Seller may:
- offer a delivery method in a supported zone;
- set any non-negative fee;
- set the fee to `0.00` for FREE delivery;
- disable a method/zone when they do not deliver there.

`PICKUP` is always zero-fee and does not require a configurable rate. `LEAD_CONTACT_SELLER` remains outside direct checkout.

## New persistence

Flyway `V13__create_seller_shipping_rates.sql` creates `seller_shipping_rates` keyed by seller + zone + fulfilment type. Existing Sellers are seeded from the current platform defaults so checkout behaviour is preserved on upgrade.

## Seller API

- `GET /api/v1/seller/shipping/zones`
- `PUT /api/v1/seller/shipping/zones/{zoneId}/rates/{fulfillmentType}`

Request body:

```json
{
  "baseFee": 0,
  "active": true
}
```

`baseFee: 0` means free delivery.

## Checkout behaviour

Checkout now resolves shipping as:

`Buyer address -> NexaMarket supported zone -> Seller-specific active rate -> persisted shipment snapshot`

Each seller/fulfilment group can therefore have a different shipping fee in the same cart.

## Admin responsibility

The existing `/api/v1/admin/shipping` API remains a governance/template layer. Updating an Admin default does not overwrite a Seller's saved commercial rate.
