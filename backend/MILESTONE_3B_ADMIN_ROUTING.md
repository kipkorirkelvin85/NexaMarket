# NexaMarket Milestone 3B - Admin Bootstrap & Role Routing

## Added

- Controlled initial ADMIN bootstrap using environment variables.
- Public registration remains blocked from creating ADMIN users.
- ADMIN-only seller and agent verification endpoints.
- Seller/agent pending list filtering.
- Buyer onboarding remains available and now participates in role-aware post-login routing.
- `/api/v1/session/route` returns a recommended frontend route plus routes for every role held by the user.
- Unmapped API/resource requests now return a clean `404 ENDPOINT_NOT_FOUND` payload rather than generic `500`.

## Initial admin bootstrap

Set these environment variables before startup:

- `ADMIN_BOOTSTRAP_ENABLED=true`
- `INITIAL_ADMIN_EMAIL=<admin email>`
- `INITIAL_ADMIN_PASSWORD=<strong password, at least 12 characters>`
- Optional: `INITIAL_ADMIN_FIRST_NAME`, `INITIAL_ADMIN_LAST_NAME`

On startup, NexaMarket creates the administrator if the account does not exist. If the email already belongs to an existing account, the ADMIN role is added. The password is only used when creating a new account.

After the first admin exists, set `ADMIN_BOOTSTRAP_ENABLED=false` again.

## Role routing

`GET /api/v1/session/route`

- ADMIN -> `/admin/dashboard`
- SELLER without profile -> `/seller/onboarding`
- SELLER pending -> `/seller/pending-verification`
- SELLER verified -> `/seller/dashboard`
- SELLER rejected -> `/seller/verification-rejected`
- AGENT without profile -> `/agent/onboarding`
- AGENT pending -> `/agent/pending-verification`
- AGENT verified -> `/agent/dashboard`
- AGENT rejected -> `/agent/verification-rejected`
- BUYER without profile -> `/buyer/onboarding`
- BUYER with profile -> `/marketplace`

For multiple roles, recommended-route precedence is ADMIN, SELLER, AGENT, BUYER. The response also returns every role route so the frontend can later offer role switching.

## Admin APIs

- `GET /api/v1/admin/sellers?verificationStatus=PENDING`
- `PATCH /api/v1/admin/sellers/{sellerProfileId}/verification`
- `GET /api/v1/admin/agents?verificationStatus=PENDING`
- `PATCH /api/v1/admin/agents/{agentProfileId}/verification`

Decision body:

```json
{
  "verificationStatus": "VERIFIED"
}
```

Allowed decisions: `VERIFIED` or `REJECTED`.
