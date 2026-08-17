# NexaMarket Milestone 10A - Shipping & Fulfilment Backend

Milestone 10A replaces the temporary checkout shipping constants with a persistent shipping domain.

## What it adds

- Shipping zones and configurable rates stored in MySQL.
- Seeded Nairobi Metro and Kenya Nationwide zones for development/testing.
- Rates per fulfillment type: STANDARD_DELIVERY, LOCAL_DELIVERY and HEAVY_DELIVERY.
- PICKUP remains zero-fee.
- LEAD_CONTACT_SELLER remains outside direct checkout.
- LOCAL_DELIVERY requires the buyer destination city to match the seller city.
- Cross-country delivery is rejected by the current foundation.
- Checkout shipment groups persisted by seller + fulfillment type.
- Multi-seller carts receive separate shipment groups and delivery fees.
- Checkout response now includes `shipments` in addition to aggregate `shippingAmount`.
- Admin shipping-rate inspection and update endpoints.

## Seeded development rates

### Nairobi Metro
- STANDARD_DELIVERY: KSh 300
- LOCAL_DELIVERY: KSh 200
- HEAVY_DELIVERY: KSh 1,500

### Kenya Nationwide
- STANDARD_DELIVERY: KSh 500
- LOCAL_DELIVERY: KSh 400 (only eligible when seller and buyer cities match)
- HEAVY_DELIVERY: KSh 2,500

These are development business rules, not courier-provider quotes.

## Admin endpoints

- `GET /api/v1/admin/shipping/zones`
- `PUT /api/v1/admin/shipping/zones/{zoneId}/rates/{fulfillmentType}`

Example request body:

```json
{
  "baseFee": 350,
  "active": true
}
```

## Checkout integration

`POST /api/v1/buyer/checkout/sessions` still creates the checkout session. The shipping engine now:

1. Resolves the buyer address to the most specific active shipping zone.
2. Validates seller/fulfillment eligibility.
3. Groups cart items by seller + fulfillment type.
4. Prices each shipment group from the database.
5. Persists the shipment groups with the checkout session.
6. Returns both total shipping and the group breakdown.

Courier APIs, tracking numbers and dispatch events are intentionally deferred to the later courier/order-fulfilment integration milestone.
