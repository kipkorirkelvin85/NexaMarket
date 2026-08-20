B3 Buyer Support Hub overlay

Scope:
- Adds /buyer/support as a buyer-facing support routing hub.
- Adds Support to the Buyer dashboard navigation.
- Reuses existing Orders, Inquiries, Refunds and Safety routes.
- Reads supportEmail, supportPhone and buyerSupportMessage from /api/v1/marketplace/settings.
- No backend code, no database migration and no financial/order state mutation.

Validation:
1. npm run build -- --webpack
2. Run backend/frontend locally.
3. Visit /buyer/support as a Buyer.
4. Verify links to Orders, Inquiries, Refunds and Safety.
5. Verify support email/phone/help message render from Admin Marketplace Settings.
