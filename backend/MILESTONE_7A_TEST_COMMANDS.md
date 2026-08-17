# Milestone 7A PowerShell smoke test

Assumes backend is running on `http://localhost:8080`, Agent is verified, and product 1 is saved in My Promotions.

```powershell
$agentLoginBody = @{ email = "hillary.agent@example.com"; password = "StrongPass123!" } | ConvertTo-Json
$agentLogin = Invoke-RestMethod -Uri "http://localhost:8080/api/v1/auth/login" -Method Post -ContentType "application/json" -Body $agentLoginBody
$agentToken = $agentLogin.accessToken
```

If product 1 is not saved:

```powershell
Invoke-RestMethod -Uri "http://localhost:8080/api/v1/agent/promotions/1" -Method Post -Headers @{ Authorization = "Bearer $agentToken" }
```

Create/read Share Kit:

```powershell
$shareKit = Invoke-RestMethod -Uri "http://localhost:8080/api/v1/agent/promotions/1/share-kit" -Method Get -Headers @{ Authorization = "Bearer $agentToken" }
$shareKit
```

Register a public click:

```powershell
$click = Invoke-RestMethod -Uri "http://localhost:8080/api/v1/referrals/$($shareKit.referralCode)/click" -Method Post
$click
```

Read Share Kit again and confirm `trackedClicks` increased:

```powershell
Invoke-RestMethod -Uri "http://localhost:8080/api/v1/agent/promotions/1/share-kit" -Method Get -Headers @{ Authorization = "Bearer $agentToken" }
```
