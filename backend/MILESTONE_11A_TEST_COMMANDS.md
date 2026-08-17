# Milestone 11A PowerShell acceptance sequence

Prerequisites: MySQL and Spring Boot running; BUYER has a non-empty cart; a fresh READY checkout exists.

## Create order from checkout

```powershell
$orderBody = @{
  checkoutSessionId = $checkout.id
} | ConvertTo-Json

$order = Invoke-RestMethod `
  -Uri "http://localhost:8080/api/v1/buyer/orders" `
  -Method Post `
  -ContentType "application/json" `
  -Body $orderBody `
  -Headers @{ Authorization = "Bearer $buyerToken" }

$order
```

Expected: `status = PENDING_PAYMENT`, a generated `NX-...` order number, immutable item/shipping snapshots, and paymentDueAt.

## Idempotency

Repeat the same POST. It must return the same order ID/order number and must not reserve stock twice.

## Buyer history

```powershell
Invoke-RestMethod `
  -Uri "http://localhost:8080/api/v1/buyer/orders" `
  -Method Get `
  -Headers @{ Authorization = "Bearer $buyerToken" }
```

## Seller view

```powershell
Invoke-RestMethod `
  -Uri "http://localhost:8080/api/v1/seller/orders" `
  -Method Get `
  -Headers @{ Authorization = "Bearer $sellerToken" }
```

## Cancel before payment

```powershell
Invoke-RestMethod `
  -Uri "http://localhost:8080/api/v1/buyer/orders/$($order.id)/cancel" `
  -Method Post `
  -Headers @{ Authorization = "Bearer $buyerToken" }
```

Expected: order `CANCELLED`; Seller order `CANCELLED`; inventory reservation released; sold quantity unchanged.
