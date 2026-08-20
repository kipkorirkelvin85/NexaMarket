NexaMarket Remaining Marketplace Settings overlay

Adds:
- V29 marketplace_settings singleton configuration
- Admin GET/PUT /api/v1/admin/settings/marketplace
- Public GET /api/v1/marketplace/settings
- Admin-configurable minimum Agent payout
- Marketplace ordering switch (enforced at checkout and order creation)
- Seller and Agent registration switches (backend enforced; registration UI reflects availability)
- Product submission switch (backend enforced)
- Maintenance mode for new registration, product submission and ordering flows
- Support email, support phone and Buyer help message
- Admin audit logging for settings updates
- Existing Platform Fee setting preserved unchanged
- No secrets/provider credentials exposed through settings

Validation:
1. ./mvnw clean compile
2. npm run build -- --webpack
3. Start backend and allow Flyway V29 to apply
4. export ADMIN_TOKEN=...
5. ./test_marketplace_settings.sh

The smoke test writes the current settings back unchanged to verify update + audit behavior without intentionally changing marketplace behavior.
