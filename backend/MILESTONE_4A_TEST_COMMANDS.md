# Milestone 4A PowerShell smoke tests

Assumes backend is running, `$adminToken` is an ADMIN token and `$sellerToken` is the verified SELLER token.

## Public categories
```powershell
Invoke-RestMethod -Uri "http://localhost:8080/api/v1/catalog/categories" -Method Get
```

## Create a seller draft product
First get categories and note the Fashion category id:
```powershell
$categories = Invoke-RestMethod -Uri "http://localhost:8080/api/v1/catalog/categories" -Method Get
$categories | Format-Table id,name,slug
```

Then replace `2` below if needed:
```powershell
$productBody = @{
  categoryId = 2
  name = "Classic Cotton Shirt"
  description = "Comfortable cotton shirt for everyday wear."
  price = 2500
  agentCommission = 250
  fulfillmentType = "STANDARD_DELIVERY"
  imageUrls = @("https://example.com/products/shirt-front.jpg")
  attributes = @{
    brand = "Nexa Basics"
    color = "Navy"
    size = "L"
  }
} | ConvertTo-Json -Depth 5

$product = Invoke-RestMethod `
  -Uri "http://localhost:8080/api/v1/seller/products" `
  -Method Post `
  -ContentType "application/json" `
  -Body $productBody `
  -Headers @{ Authorization = "Bearer $sellerToken" }

$product
```

Expected `status : DRAFT`.

## List seller products
```powershell
Invoke-RestMethod `
  -Uri "http://localhost:8080/api/v1/seller/products" `
  -Method Get `
  -Headers @{ Authorization = "Bearer $sellerToken" }
```
