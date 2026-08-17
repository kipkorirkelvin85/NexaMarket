# NexaMarket Milestone 7A — Share Kit & Referral Backend Foundation

This milestone extends the validated Agent Marketplace with product-specific referral identities and public attribution capture.

## Added

- One durable referral link per active Agent promotion.
- Unique product-specific referral codes (`NX-XXXXXXXXXX`).
- Agent Share Kit endpoint with product, price, commission, agent code, referral URL and tracked-click count.
- Public referral-click endpoint that issues an opaque attribution token.
- Only a SHA-256 hash of the attribution token is stored in MySQL.
- Configurable attribution lifetime (default: 30 days).
- Referral links stop resolving when the promotion, Agent or product is no longer active.
- Click counts are auditable from persisted referral-click rows.

## Endpoints

- `GET /api/v1/agent/promotions/{productId}/share-kit`
- `POST /api/v1/referrals/{referralCode}/click` (public)

## Important boundary

A referral click does **not** create commission or earnings. Later checkout/order milestones will validate attribution and create commission only when an order qualifies under the financial rules.
