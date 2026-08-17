# NexaMarket Milestone 4B - Inventory, Variants & Product Publishing

## Scope

Milestone 4B turns a draft catalogue product into a sellable marketplace listing.

### Variant / SKU model
- A product can have one or many variants.
- Every variant has a globally unique SKU.
- A variant can optionally override the product base price.
- Variant attributes are flexible key/value pairs (for example color/size or storage/color).
- Variants can be deactivated without deleting historical data.

### Inventory model
Each variant has one inventory item tracking:
- on-hand quantity
- reserved quantity
- available quantity = on-hand - reserved
- cumulative sold quantity
- optimistic-lock version

Every stock change is written to `inventory_movements` for auditability.

### Publishing rules
A Seller can publish only when:
- the Seller is VERIFIED,
- the product is not SUSPENDED or ARCHIVED,
- at least one product image exists,
- at least one active variant exists,
- at least one unit of active-variant stock is available.

Published products use `ACTIVE`. If stock falls to zero, the service can transition them to `OUT_OF_STOCK`. Restocking returns an out-of-stock product to `ACTIVE`.

### Public catalogue
Public endpoints expose only active products and only active variants with available stock.

## Seller endpoints

- `POST /api/v1/seller/products/{productId}/variants`
- `PUT /api/v1/seller/products/{productId}/variants/{variantId}`
- `POST /api/v1/seller/products/{productId}/variants/{variantId}/stock-adjustments`
- `GET /api/v1/seller/products/{productId}/inventory`
- `GET /api/v1/seller/products/{productId}/variants/{variantId}/movements`
- `POST /api/v1/seller/products/{productId}/publish`
- `POST /api/v1/seller/products/{productId}/unpublish`
- `POST /api/v1/seller/products/{productId}/archive`

## Public endpoints

- `GET /api/v1/catalog/products`
- `GET /api/v1/catalog/products?category=electronics`
- `GET /api/v1/catalog/products/{slug}`

## Future checkout integration
`InventoryService` already contains transaction-safe reserve, release-reservation and confirm-sale operations. The checkout/order milestone will use these operations instead of directly decrementing stock.
