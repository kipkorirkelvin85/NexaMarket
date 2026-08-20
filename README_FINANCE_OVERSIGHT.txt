NexaMarket Commission / Wallet / Payout Oversight Improvements

Overlay contents:
- Admin finance overview KPIs and operational exception counts.
- Agent wallet reconciliation across ledger entries and commission state.
- Read-only payout, settlement and commission detail endpoints with event history.
- Admin Finance UI rebuilt as reconciliation-first tabs: Exceptions, Payouts, Settlements, Commissions, Wallets.
- Order 360 deep links from commissions/reversals.
- Non-mutating smoke test: backend/test_finance_oversight.sh.

Safety:
- No schema migration is required.
- Existing payout/settlement business services remain intact.
- The new oversight UI intentionally does not expose arbitrary wallet edits or fabricate provider confirmations.
- Existing backend finance mutation endpoints are preserved for compatibility, but this milestone does not add new financial mutation paths.

Validation after extraction:
1. cd backend && ./mvnw clean compile
2. cd ../frontend && npm run build
3. Start backend and obtain a fresh ADMIN_TOKEN.
4. cd ../backend && chmod +x test_finance_oversight.sh && ./test_finance_oversight.sh
5. Visually verify /admin/finance.
