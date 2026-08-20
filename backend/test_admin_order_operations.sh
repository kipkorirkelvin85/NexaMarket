#!/usr/bin/env bash
set -euo pipefail
BASE_URL="${BASE_URL:-http://localhost:8080/api/v1}"
: "${ADMIN_TOKEN:?Set ADMIN_TOKEN}"
: "${TEST_ORDER_ID:?Set TEST_ORDER_ID to a real order ID}"
command -v jq >/dev/null || { echo "jq is required" >&2; exit 1; }
H="Authorization: Bearer ${ADMIN_TOKEN}"
echo "=== Admin Order Operations summary ==="
curl -fsS -H "$H" "$BASE_URL/admin/orders/summary" | jq -e '.totalOrders >= 0 and .exceptionOrders >= 0'
echo "=== Order detail ==="
detail="$(curl -fsS -H "$H" "$BASE_URL/admin/orders/$TEST_ORDER_ID")"
jq -e --arg id "$TEST_ORDER_ID" '(.id|tostring)==$id and (.timeline|type)=="array" and (.sellerOrders|type)=="array"' <<<"$detail" >/dev/null
order_number="$(jq -r '.orderNumber' <<<"$detail")"
echo "Order: $order_number"
echo "=== Search by order number ==="
curl -fsS -H "$H" "$BASE_URL/admin/orders?search=$order_number" | jq -e --arg id "$TEST_ORDER_ID" 'any(.content[]; (.id|tostring)==$id)' >/dev/null
echo "=== Add reversible internal support note ==="
note="$(curl -fsS -X POST -H "$H" -H 'Content-Type: application/json' -d '{"note":"TEST ONLY: Admin Order Operations smoke-test support note."}' "$BASE_URL/admin/orders/$TEST_ORDER_ID/notes")"
note_id="$(jq -er '.id' <<<"$note")"
curl -fsS -H "$H" "$BASE_URL/admin/audit-logs?action=ORDER_SUPPORT_NOTE_ADD" | jq -e --arg id "$TEST_ORDER_ID" 'any(.[]; .entityId==$id)' >/dev/null
curl -fsS -H "$H" "$BASE_URL/admin/orders/$TEST_ORDER_ID" | jq -e --arg nid "$note_id" 'any(.supportNotes[]; (.id|tostring)==$nid) and any(.timeline[]; .entityType=="ORDER_SUPPORT_NOTE" and .entityId==$nid)' >/dev/null
echo "Admin Order Operations smoke test passed for order $order_number (support note $note_id)."
