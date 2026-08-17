# NexaMarket Milestone 8C — Contact Seller / Product Inquiries

## Browser flow
- Buyer opens an ACTIVE product and clicks **Contact seller**.
- Buyer sends a message without exposing Seller private contact details.
- Buyer is redirected to `/buyer/inquiries/{id}`.
- Buyer can see all sent inquiries at `/buyer/inquiries` and continue the thread.
- Seller sees only inquiries for products owned by that Seller at `/seller/inquiries`.
- Seller can reply and close the inquiry.
- Inquiry lifecycle: OPEN → RESPONDED → OPEN (buyer follow-up) → CLOSED.

## Deferred
Orders, shipping, payment, direct off-platform contact exchange, and commission creation are not part of this milestone.
