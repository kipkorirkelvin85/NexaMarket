# Milestone 3B validation sequence (PowerShell)

## 1. Before starting Spring Boot

```powershell
$env:ADMIN_BOOTSTRAP_ENABLED="true"
$env:INITIAL_ADMIN_EMAIL="admin@nexamarket.local"
$env:INITIAL_ADMIN_PASSWORD="NexaMarketAdmin2026!Dev"
$env:INITIAL_ADMIN_FIRST_NAME="NexaMarket"
$env:INITIAL_ADMIN_LAST_NAME="Admin"
```

Keep the existing `DB_*` and `JWT_SECRET` variables from Milestones 2/3.

Start the backend once. After the admin has been created, stop Spring Boot and set:

```powershell
$env:ADMIN_BOOTSTRAP_ENABLED="false"
```

Then restart. The admin account remains in MySQL.

## 2. Login as admin

```powershell
$adminLoginBody = @{
  email = "admin@nexamarket.local"
  password = "NexaMarketAdmin2026!Dev"
} | ConvertTo-Json

$adminLogin = Invoke-RestMethod `
  -Uri "http://localhost:8080/api/v1/auth/login" `
  -Method Post `
  -ContentType "application/json" `
  -Body $adminLoginBody

$adminToken = $adminLogin.accessToken
```

## 3. Test admin routing

```powershell
Invoke-RestMethod `
  -Uri "http://localhost:8080/api/v1/session/route" `
  -Headers @{ Authorization = "Bearer $adminToken" }
```

Expected recommended route: `/admin/dashboard`.

## 4. List pending sellers

```powershell
Invoke-RestMethod `
  -Uri "http://localhost:8080/api/v1/admin/sellers?verificationStatus=PENDING" `
  -Headers @{ Authorization = "Bearer $adminToken" }
```

## 5. Verify seller profile 1 (change id if needed)

```powershell
$decision = @{ verificationStatus = "VERIFIED" } | ConvertTo-Json

Invoke-RestMethod `
  -Uri "http://localhost:8080/api/v1/admin/sellers/1/verification" `
  -Method Patch `
  -ContentType "application/json" `
  -Body $decision `
  -Headers @{ Authorization = "Bearer $adminToken" }
```

## 6. List pending agents

```powershell
Invoke-RestMethod `
  -Uri "http://localhost:8080/api/v1/admin/agents?verificationStatus=PENDING" `
  -Headers @{ Authorization = "Bearer $adminToken" }
```

## 7. Verify an agent (replace id)

```powershell
Invoke-RestMethod `
  -Uri "http://localhost:8080/api/v1/admin/agents/1/verification" `
  -Method Patch `
  -ContentType "application/json" `
  -Body $decision `
  -Headers @{ Authorization = "Bearer $adminToken" }
```

## 8. Buyer onboarding

Login as the buyer and store its access token in `$token`, then:

```powershell
$buyerProfileBody = @{
  preferredCity = "Nairobi"
  marketingOptIn = $true
} | ConvertTo-Json

Invoke-RestMethod `
  -Uri "http://localhost:8080/api/v1/onboarding/buyer" `
  -Method Post `
  -ContentType "application/json" `
  -Body $buyerProfileBody `
  -Headers @{ Authorization = "Bearer $token" }
```

Then `/api/v1/session/route` should change from `/buyer/onboarding` to `/marketplace`.

## 9. Verify 404 cleanup

With any valid token:

```powershell
Invoke-RestMethod `
  -Uri "http://localhost:8080/api/v1/this-endpoint-does-not-exist" `
  -Headers @{ Authorization = "Bearer $token" }
```

Expected HTTP 404 with code `ENDPOINT_NOT_FOUND`.
