#!/usr/bin/env bash
set -euo pipefail

BASE_URL="${BASE_URL:-http://localhost:8080/api/v1}"
: "${ADMIN_TOKEN:?Set ADMIN_TOKEN}"
: "${BUYER_TOKEN:?Set BUYER_TOKEN}"
: "${SELLER_TOKEN:?Set SELLER_TOKEN}"
: "${AGENT_TOKEN:?Set AGENT_TOKEN}"
: "${TEST_PRODUCT_ID:?Set TEST_PRODUCT_ID to an explicitly approved reversible test product}"
command -v jq >/dev/null || { echo "jq is required" >&2; exit 1; }

auth(){ local token="$1";shift;curl -fsS -H "Authorization: Bearer ${token}" -H "Content-Type: application/json" "$@"; }
product="$(auth "$ADMIN_TOKEN" "${BASE_URL}/admin/products/${TEST_PRODUCT_ID}")"
slug="$(jq -r '.slug' <<<"$product")"
initial="$(jq -r '.status' <<<"$product")"
if [[ "$initial" == "SUSPENDED" ]]; then echo "TEST_PRODUCT_ID is already suspended; select a safe non-suspended product." >&2;exit 1;fi

echo "Testing product ${TEST_PRODUCT_ID} (${slug}) from lifecycle state ${initial}"
auth "$ADMIN_TOKEN" -X PATCH -d '{"reasonCode":"OTHER","note":"TEST ONLY: reversible Product Governance smoke test."}' "${BASE_URL}/admin/products/${TEST_PRODUCT_ID}/suspend" | jq -e '.status == "SUSPENDED"' >/dev/null

auth "$ADMIN_TOKEN" "${BASE_URL}/admin/audit-logs?action=PRODUCT_SUSPEND" | jq -e --arg id "$TEST_PRODUCT_ID" 'any(.[]; .entityId == $id)' >/dev/null
auth "$SELLER_TOKEN" "${BASE_URL}/notifications/recent" | jq -e --arg id "$TEST_PRODUCT_ID" 'any(.[]; .entityType == "PRODUCT" and .entityId == $id and .title == "Product suspended")' >/dev/null

curl -fsS "${BASE_URL}/catalog/products" | jq -e --arg id "$TEST_PRODUCT_ID" 'all(.[]; (.id|tostring) != $id)' >/dev/null
auth "$AGENT_TOKEN" "${BASE_URL}/agent/marketplace/products" | jq -e --arg id "$TEST_PRODUCT_ID" 'all(.[]; (.id|tostring) != $id)' >/dev/null
direct_status="$(curl -sS -o /dev/null -w '%{http_code}' "${BASE_URL}/catalog/products/${slug}")"
[[ "$direct_status" == "404" ]] || { echo "Expected suspended direct URL to return 404, got ${direct_status}" >&2;exit 1; }

if [[ -n "${TEST_VARIANT_ID:-}" ]]; then
  cart_status="$(curl -sS -o /tmp/nexamarket-product-governance-cart.json -w '%{http_code}' -H "Authorization: Bearer ${BUYER_TOKEN}" -H "Content-Type: application/json" -X POST -d "{\"variantId\":${TEST_VARIANT_ID},\"quantity\":1}" "${BASE_URL}/buyer/cart/items")"
  [[ "$cart_status" == "409" || "$cart_status" == "400" ]] || { echo "Expected suspended product cart rejection, got ${cart_status}" >&2;exit 1; }
else
  echo "TEST_VARIANT_ID not set; skipping direct cart-add rejection check."
fi

auth "$ADMIN_TOKEN" -X PATCH -d '{"note":"TEST ONLY: smoke test complete; restore exact prior lifecycle state."}' "${BASE_URL}/admin/products/${TEST_PRODUCT_ID}/restore" | jq -e --arg initial "$initial" '.status == $initial' >/dev/null
auth "$ADMIN_TOKEN" "${BASE_URL}/admin/audit-logs?action=PRODUCT_RESTORE" | jq -e --arg id "$TEST_PRODUCT_ID" 'any(.[]; .entityId == $id)' >/dev/null
auth "$SELLER_TOKEN" "${BASE_URL}/notifications/recent" | jq -e --arg id "$TEST_PRODUCT_ID" 'any(.[]; .entityType == "PRODUCT" and .entityId == $id and .title == "Product restored")' >/dev/null

echo "Product Governance smoke test passed and product returned to ${initial}."
