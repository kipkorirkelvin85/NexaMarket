# Milestone 10A PowerShell acceptance test

Assumptions:
- Backend is running on port 8080.
- MySQL is running.
- Existing Buyer: `hillary.buyer@example.com`
- Existing Samsung TV variant id: `1`
- Existing Nairobi delivery address id: `1`

## 1. Admin - inspect shipping configuration

```powershell
$adminLoginBody = @{ email = "admin@nexamarket.local"; password = "NexaMarketAdmin2026!Dev" } | ConvertTo-Json
$adminLogin = Invoke-RestMethod -Uri "http://localhost:8080/api/v1/auth/login" -Method Post -ContentType "application/json" -Body $adminLoginBody
$adminToken = $adminLogin.accessToken
Invoke-RestMethod -Uri "http://localhost:8080/api/v1/admin/shipping/zones" -Method Get -Headers @{ Authorization = "Bearer $adminToken" }
```

Expected: Nairobi Metro and Kenya Nationwide zones with active rates.

## 2. Buyer login

```powershell
$buyerLoginBody = @{ email = "hillary.buyer@example.com"; password = "StrongPass123!" } | ConvertTo-Json
$buyerLogin = Invoke-RestMethod -Uri "http://localhost:8080/api/v1/auth/login" -Method Post -ContentType "application/json" -Body $buyerLoginBody
$buyerToken = $buyerLogin.accessToken
```

## 3. Ensure one TV is in cart

```powershell
Invoke-RestMethod -Uri "http://localhost:8080/api/v1/buyer/cart/items" -Method Delete -Headers @{ Authorization = "Bearer $buyerToken" }
$cartBody = @{ variantId = 1; quantity = 1 } | ConvertTo-Json
Invoke-RestMethod -Uri "http://localhost:8080/api/v1/buyer/cart/items" -Method Post -ContentType "application/json" -Body $cartBody -Headers @{ Authorization = "Bearer $buyerToken" }
```

## 4. Create a new checkout

Use a unique idempotency key each test run.

```powershell
$checkoutBody = @{
  addressId = 1
  attributionToken = $null
  idempotencyKey = "shipping-test-001"
} | ConvertTo-Json

$checkout = Invoke-RestMethod -Uri "http://localhost:8080/api/v1/buyer/checkout/sessions" -Method Post -ContentType "application/json" -Body $checkoutBody -Headers @{ Authorization = "Bearer $buyerToken" }
$checkout
$checkout.shipments
```

For a Nairobi STANDARD_DELIVERY TV, expected values are approximately:
- subtotal: 58000
- shippingAmount: 300
- totalAmount: 58300
- shipment seller: Hillary General Traders
- zone: Nairobi Metro
- fulfillment: STANDARD_DELIVERY

## 5. Cancel checkout and release inventory

```powershell
Invoke-RestMethod -Uri "http://localhost:8080/api/v1/buyer/checkout/sessions/$($checkout.id)/cancel" -Method Post -Headers @{ Authorization = "Bearer $buyerToken" }
```

## 6. Optional - update a development rate as Admin

First use the zone listing to get the Nairobi zone id, then:

```powershell
$rateBody = @{ baseFee = 350; active = $true } | ConvertTo-Json
Invoke-RestMethod -Uri "http://localhost:8080/api/v1/admin/shipping/zones/1/rates/STANDARD_DELIVERY" -Method Put -ContentType "application/json" -Body $rateBody -Headers @{ Authorization = "Bearer $adminToken" }
```

A new checkout should then use KSh 350 for that shipment group.
