# Milestone 6A PowerShell acceptance flow

1. Start backend.
2. Login as a VERIFIED AGENT and store `$agentToken`.
3. List eligible products:
   `GET /api/v1/agent/marketplace/products`
4. Filter category:
   `GET /api/v1/agent/marketplace/products?category=electronics`
5. Read summary:
   `GET /api/v1/agent/marketplace/summary`
6. Save Samsung TV product id 1:
   `POST /api/v1/agent/promotions/1`
7. List saved promotions:
   `GET /api/v1/agent/promotions`
8. Remove it:
   `DELETE /api/v1/agent/promotions/1`

Expected product eligibility for the current Samsung TV: it must be ACTIVE, have available stock and agentCommission > 0.
