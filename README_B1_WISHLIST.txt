NexaMarket B1 - Buyer Wishlist overlay

Adds:
- V30 buyer_wishlist_items migration
- Buyer-scoped wishlist REST API
- /buyer/wishlist page
- Buyer navigation entry
- Product-detail Wishlist toggle
- Product Governance / stock-aware availability display
- Reversible smoke test

Install from project root:
  unzip -o ~/Downloads/NexaMarket_B1_Wishlist_Overlay.zip

Validate:
  cd backend && ./mvnw clean compile
  cd ../frontend && npm run build -- --webpack

Runtime smoke test requires BUYER_TOKEN and TEST_PRODUCT_ID:
  cd backend
  chmod +x test_wishlist.sh
  ./test_wishlist.sh
