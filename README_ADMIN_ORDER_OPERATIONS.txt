NexaMarket Admin Order Operations / Order 360 Overlay
=====================================================

This overlay is built against the supplied current NexaMarket source snapshot (migrations through V27).

Adds:
- V28 admin_order_support_notes migration and supporting indexes
- /api/v1/admin/orders summary/list/detail APIs
- Admin-only internal support notes with audit action ORDER_SUPPORT_NOTE_ADD
- Order 360 aggregation across Buyer, Seller orders/items, payments/attempts, shipments/events,
  refunds, historical financial snapshots, Agent commissions, Trust & Safety cases and timeline
- /admin/orders and /admin/orders/[id]
- Admin Orders navigation item
- backend/test_admin_order_operations.sh

Important safety rules:
- No order deletion
- No unrestricted order-status editing
- No payment/finance history rewriting
- Specialist mutations remain in Payments, Shipping, Refunds, Finance, Trust & Safety and Product Governance

Install from project root:
  unzip -o ~/Downloads/NexaMarket_Admin_Order_Operations.zip -d ~/Documents/spring-next-project

Validate backend:
  cd ~/Documents/spring-next-project/backend
  ./mvnw clean compile

Validate frontend:
  cd ~/Documents/spring-next-project/frontend
  npm run build -- --webpack

Smoke test (backend running):
  export ADMIN_TOKEN="..."
  export TEST_ORDER_ID="<real order id>"
  cd ~/Documents/spring-next-project/backend
  chmod +x test_admin_order_operations.sh
  ./test_admin_order_operations.sh
