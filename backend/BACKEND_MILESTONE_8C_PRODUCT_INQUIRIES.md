# NexaMarket Milestone 8C — Product Inquiry / Contact Seller

## Scope
- Buyer opens an inquiry from an ACTIVE product.
- Buyer and the owning verified Seller can exchange messages.
- Seller private phone/email is not exposed by the public product endpoint.
- Inquiry states: OPEN, RESPONDED, CLOSED.
- Seller can only see inquiries for products owned by that Seller profile.
- Buyer can only see inquiries they created.
- No order, payment, shipping or commission is created from an inquiry.

## Endpoints
### Buyer
- `POST /api/v1/buyer/inquiries`
- `GET /api/v1/buyer/inquiries`
- `GET /api/v1/buyer/inquiries/{id}`
- `POST /api/v1/buyer/inquiries/{id}/messages`
- `POST /api/v1/buyer/inquiries/{id}/close`

### Seller
- `GET /api/v1/seller/inquiries`
- `GET /api/v1/seller/inquiries?status=OPEN`
- `GET /api/v1/seller/inquiries/{id}`
- `POST /api/v1/seller/inquiries/{id}/messages`
- `POST /api/v1/seller/inquiries/{id}/close`
