# NexaMarket Milestone 4A - Multi-Category Catalogue & Product Foundation

This milestone adds the category-neutral catalogue architecture used by the Seller Product Management and public marketplace phases.

## Included
- Hierarchical categories with public read endpoints.
- Admin-managed category creation and category attribute definitions.
- Category-specific attribute schema (`TEXT`, `NUMBER`, `BOOLEAN`, `SELECT`).
- Product foundation with seller ownership, category, price, fixed agent commission, fulfillment type, images, attributes and lifecycle status.
- Seller-only draft product creation/update/list APIs.
- Product creation restricted to VERIFIED sellers.
- Server-generated unique product slugs.
- Flyway V4 migration with initial broad NexaMarket categories.

## Product statuses
`DRAFT`, `ACTIVE`, `OUT_OF_STOCK`, `SUSPENDED`, `ARCHIVED`.

Milestone 4A intentionally creates products as DRAFT only. Publishing, inventory, variants/SKUs and stock reservation are Milestone 4B.

## Fulfillment types
- STANDARD_DELIVERY
- LOCAL_DELIVERY
- HEAVY_DELIVERY
- PICKUP
- LEAD_CONTACT_SELLER
