# Milestone 4B PowerShell test sequence

Assumes `$sellerToken` is a valid token for a VERIFIED seller and `$productId` points to an existing draft product.

## Create a default variant with stock

```powershell
$variantBody = @{
  name = "Default"
  sku = "SAMSUNG-TV-55-001"
  priceOverride = $null
  initialStock = 8
  attributes = @{}
} | ConvertTo-Json -Depth 5

$variant = Invoke-RestMethod `
  -Uri "http://localhost:8080/api/v1/seller/products/$productId/variants" `
  -Method Post `
  -ContentType "application/json" `
  -Body $variantBody `
  -Headers @{ Authorization = "Bearer $sellerToken" }
```

## Check inventory

```powershell
Invoke-RestMethod `
  -Uri "http://localhost:8080/api/v1/seller/products/$productId/inventory" `
  -Method Get `
  -Headers @{ Authorization = "Bearer $sellerToken" }
```

## Add five units

```powershell
$stockBody = @{ quantityDelta = 5; note = "Supplier restock" } | ConvertTo-Json
Invoke-RestMethod `
  -Uri "http://localhost:8080/api/v1/seller/products/$productId/variants/$($variant.id)/stock-adjustments" `
  -Method Post `
  -ContentType "application/json" `
  -Body $stockBody `
  -Headers @{ Authorization = "Bearer $sellerToken" }
```

## Publish

```powershell
Invoke-RestMethod `
  -Uri "http://localhost:8080/api/v1/seller/products/$productId/publish" `
  -Method Post `
  -Headers @{ Authorization = "Bearer $sellerToken" }
```

## Public listing

```powershell
Invoke-RestMethod "http://localhost:8080/api/v1/catalog/products"
```
