# NexaMarket Milestone 3 - Marketplace Profiles and Onboarding

## Delivered

- Buyer profile onboarding, retrieval and update.
- Seller profile onboarding, retrieval and update.
- Agent profile onboarding, retrieval and update.
- Role-aware endpoint authorization with method security.
- Seller and agent verification states: PENDING, VERIFIED, REJECTED.
- Seller and agent operational states: ACTIVE, SUSPENDED, CLOSED.
- Cryptographically-random unique agent codes in the form `AGT-XXXXXXXX`.
- Aggregate `/api/v1/profiles/me` endpoint for frontend routing and onboarding decisions.
- Flyway migration V3 creates `buyer_profiles`, `seller_profiles`, and `agent_profiles`.

## Important business behavior

- A user can only create the profile matching a role already present in the JWT.
- A seller or agent starts with verification status `PENDING`.
- Verification is intentionally not self-service; future admin functionality will approve/reject profiles.
- Agent codes are platform-generated and cannot be chosen or changed by agents.
- Financial settlement details are intentionally deferred to the later settlement/payout milestone.
- Shipping addresses are intentionally deferred to the cart/checkout/shipping milestones.

## Endpoints

Authenticated aggregate profile:

- `GET /api/v1/profiles/me`

Buyer:

- `POST /api/v1/onboarding/buyer`
- `GET /api/v1/profiles/buyer/me`
- `PUT /api/v1/profiles/buyer/me`

Seller:

- `POST /api/v1/onboarding/seller`
- `GET /api/v1/profiles/seller/me`
- `PUT /api/v1/profiles/seller/me`

Agent:

- `POST /api/v1/onboarding/agent`
- `GET /api/v1/profiles/agent/me`
- `PUT /api/v1/profiles/agent/me`

## Next milestone

Milestone 4 will connect authentication/onboarding to the Next.js frontend and create the real register, login, role selection and onboarding screens using the approved NexaMarket design system.
