# NexaMarket Milestone 6A - Agent Marketplace Backend

This milestone implements the backend foundation for roadmap Phase 12 (Agent Marketplace).

## Scope
- Verified ACTIVE agents can browse products eligible for promotion.
- Eligible product rules: ACTIVE product, available stock > 0, agent commission > 0.
- Agents can filter by category and inspect product earning potential.
- Agents can save/remove products in a personal promotion catalogue.
- Agent marketplace summary exposes eligible count, saved count and highest available commission.
- Pending/rejected/suspended agents cannot use the marketplace.

## Endpoints
- GET /api/v1/agent/marketplace/products
- GET /api/v1/agent/marketplace/products?category=electronics
- GET /api/v1/agent/marketplace/products/{slug}
- GET /api/v1/agent/marketplace/summary
- GET /api/v1/agent/promotions
- POST /api/v1/agent/promotions/{productId}
- DELETE /api/v1/agent/promotions/{productId}

## Intentionally deferred
Milestone 6A does NOT generate referral links/codes, share-kit assets, click tracking or commissions. Those remain in the next roadmap milestones.
