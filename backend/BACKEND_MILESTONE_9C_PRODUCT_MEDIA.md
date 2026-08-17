# NexaMarket Milestone 9C - Product Media Upload & Agent Download

## Scope

Milestone 9C adds real product-image file handling without changing the existing catalogue, cart, checkout, inquiry or referral business rules.

### Seller capabilities
- Upload JPEG/PNG images through multipart upload.
- Maximum 5 MB per image and 8 images per product.
- List product media.
- Choose a primary image.
- Reorder images.
- Delete images.
- Product ownership and verified-Seller checks apply to media mutations.

### Agent capabilities
- Share Kit includes every product image.
- Locally uploaded images can be downloaded from the Share Kit.
- Download authorization requires a verified Agent and an ACTIVE saved promotion for that product.
- External legacy image URLs remain viewable but are not proxied as downloads.

### Storage
Development storage defaults to `./nexamarket-media` and is configurable using `MEDIA_STORAGE_ROOT`.
`PUBLIC_API_BASE_URL` controls the absolute URL written to uploaded image records.

Production object storage (S3/Cloudinary-compatible storage) can replace the local storage service later without changing product ownership rules.

## New endpoints

- `GET /api/v1/seller/products/{productId}/media`
- `POST /api/v1/seller/products/{productId}/media` (`multipart/form-data`, field `files`)
- `POST /api/v1/seller/products/{productId}/media/{imageId}/primary`
- `PUT /api/v1/seller/products/{productId}/media/order`
- `DELETE /api/v1/seller/products/{productId}/media/{imageId}`
- `GET /api/v1/media/product-images/{imageId}` (public image rendering)
- `GET /api/v1/agent/promotions/{productId}/media/{imageId}/download` (authorized Agent download)

## Migration

`V11__add_product_media_metadata.sql`
