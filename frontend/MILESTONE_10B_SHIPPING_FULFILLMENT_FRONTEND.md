# NexaMarket Milestone 10B — Shipping & Fulfilment Frontend

Milestone 10B surfaces the Milestone 10A shipping engine in the Next.js UI.

## Buyer checkout

A READY checkout renders the persisted shipment groups returned by Spring Boot, including Seller, fulfilment type, matched shipping zone, item count, and shipping fee. The frontend does not calculate shipping rates.

## Admin shipping configuration

Route: `/admin/shipping`

Admins can view shipping zones and update/activate fulfilment rates. New checkout sessions use the latest backend rate configuration.

## Scope boundary

No live courier API, order creation, payment capture, or Agent commission creation is added in 10B.
