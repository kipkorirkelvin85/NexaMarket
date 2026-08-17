# NexaMarket Milestone 2B - Authentication and Roles

## What this milestone adds

- Spring Security with stateless bearer-token authentication.
- BCrypt password hashing.
- JWT access tokens (15 minutes by default).
- Rotating opaque refresh tokens (30 days by default).
- Refresh token hashes stored in MySQL; raw refresh tokens are never stored.
- HttpOnly refresh-token cookie for the web frontend.
- Public registration for BUYER, SELLER, or AGENT.
- ADMIN self-registration is blocked.
- Login, refresh, logout, and current-user endpoints.
- CORS configured for the Next.js development origin.
- Consistent JSON errors for authentication and authorization failures.
- Flyway V2 migration for refresh_tokens.

## New endpoints

- POST /api/v1/auth/register
- POST /api/v1/auth/login
- POST /api/v1/auth/refresh
- POST /api/v1/auth/logout
- GET  /api/v1/auth/me

`/api/v1/health` remains public. Other endpoints are authenticated by default.

## Registration request

```json
{
  "email": "buyer@example.com",
  "phoneNumber": "+254700000000",
  "password": "StrongPass123!",
  "firstName": "Jane",
  "lastName": "Doe",
  "role": "BUYER"
}
```

`role` can be BUYER, SELLER, or AGENT. If omitted, BUYER is used. ADMIN is rejected.

## Login request

```json
{
  "email": "buyer@example.com",
  "password": "StrongPass123!"
}
```

## Authentication response

```json
{
  "tokenType": "Bearer",
  "accessToken": "<jwt>",
  "expiresInSeconds": 900,
  "user": {
    "id": 1,
    "email": "buyer@example.com",
    "phoneNumber": "+254700000000",
    "firstName": "Jane",
    "lastName": "Doe",
    "status": "ACTIVE",
    "emailVerified": false,
    "phoneVerified": false,
    "roles": ["BUYER"]
  }
}
```

A rotating refresh token is sent as an HttpOnly cookie named `nexamarket_refresh`. The raw refresh token is not included in JSON and is not stored in the database.

## Required environment variables

Existing database variables continue to apply:

- DB_URL
- DB_USERNAME
- DB_PASSWORD

This milestone adds:

- JWT_SECRET (required; at least 32 bytes of secret material, Base64 recommended)

Optional:

- JWT_ISSUER (default `nexamarket-backend`)
- ACCESS_TOKEN_MINUTES (default 15)
- REFRESH_TOKEN_DAYS (default 30)
- ALLOWED_ORIGINS (default `http://localhost:3000`)
- REFRESH_COOKIE_NAME (default `nexamarket_refresh`)
- REFRESH_COOKIE_SECURE (default false for local HTTP development; set true in production HTTPS)
- REFRESH_COOKIE_SAME_SITE (default Lax)

## PowerShell: create a secure JWT secret for the current terminal

```powershell
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$bytes = New-Object byte[] 32
$rng.GetBytes($bytes)
$env:JWT_SECRET = [Convert]::ToBase64String($bytes)
$rng.Dispose()
```

Do not commit this value to Git.

## PowerShell test flow

Create one session so the HttpOnly refresh cookie is retained:

```powershell
$webSession = New-Object Microsoft.PowerShell.Commands.WebRequestSession
```

Register:

```powershell
$registerBody = @{
  email = "buyer1@nexamarket.local"
  phoneNumber = "+254700000001"
  password = "StrongPass123!"
  firstName = "Test"
  lastName = "Buyer"
  role = "BUYER"
} | ConvertTo-Json

$auth = Invoke-RestMethod `
  -Uri "http://localhost:8080/api/v1/auth/register" `
  -Method Post `
  -ContentType "application/json" `
  -Body $registerBody `
  -WebSession $webSession
```

Call the protected current-user endpoint:

```powershell
$accessToken = $auth.accessToken
Invoke-RestMethod `
  -Uri "http://localhost:8080/api/v1/auth/me" `
  -Headers @{ Authorization = "Bearer $accessToken" }
```

Rotate the refresh token and obtain a new access token:

```powershell
$refreshed = Invoke-RestMethod `
  -Uri "http://localhost:8080/api/v1/auth/refresh" `
  -Method Post `
  -WebSession $webSession
```

Logout (revokes the current refresh token and clears the cookie):

```powershell
Invoke-RestMethod `
  -Uri "http://localhost:8080/api/v1/auth/logout" `
  -Method Post `
  -WebSession $webSession
```

## Database change

Flyway migration V2 creates:

- refresh_tokens

Important fields include user_id, token_hash, expires_at, revoked_at, and created_at.

## Next milestone

Milestone 2C will connect the Next.js frontend to these authentication endpoints and build the real login/register/onboarding experience before seller and agent profile creation.
