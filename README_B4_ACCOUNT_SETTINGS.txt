NexaMarket B4 - Account Settings

Adds shared account editing and password-change endpoints plus the /account settings UI.

Backend:
  PATCH /api/v1/account
  POST  /api/v1/account/password

Safety/design:
- Email remains read-only; email changes require a future verification flow.
- Changing phone resets phoneVerified=false.
- Password change requires the current password.
- No database migration is required.
- Smoke test re-saves identical account data and does NOT change the password.

Install from project root:
  unzip -o ~/Downloads/NexaMarket_B4_Account_Settings_Overlay.zip

Validate:
  cd backend && ./mvnw clean compile
  cd ../frontend && npm run build -- --webpack

Runtime smoke test (backend running):
  export BUYER_TOKEN=...
  cd backend
  ./test_account_settings.sh
