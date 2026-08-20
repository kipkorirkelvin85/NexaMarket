#!/usr/bin/env bash
set -euo pipefail
BASE_URL="${BASE_URL:-http://localhost:8080/api/v1}"
: "${BUYER_TOKEN:?Set BUYER_TOKEN}"
: "${TEST_PRODUCT_ID:?Set TEST_PRODUCT_ID to a safe real product ID}"
command -v jq >/dev/null || { echo "jq is required" >&2; exit 1; }
auth=(-H "Authorization: Bearer ${BUYER_TOKEN}" -H "Content-Type: application/json")

initial="$(curl -fsS "${auth[@]}" "$BASE_URL/buyer/wishlist/products/$TEST_PRODUCT_ID/status" | jq -r '.wishlisted')"
cleanup(){
  if [[ "$initial" == "true" ]]; then
    curl -fsS -X POST "${auth[@]}" "$BASE_URL/buyer/wishlist/products/$TEST_PRODUCT_ID" >/dev/null || true
  else
    curl -fsS -X DELETE "${auth[@]}" "$BASE_URL/buyer/wishlist/products/$TEST_PRODUCT_ID" >/dev/null || true
  fi
}
trap cleanup EXIT

echo "=== Save product ==="
curl -fsS -X POST "${auth[@]}" "$BASE_URL/buyer/wishlist/products/$TEST_PRODUCT_ID" | jq -e --arg id "$TEST_PRODUCT_ID" '(.productId|tostring)==$id' >/dev/null

echo "=== Duplicate save remains idempotent ==="
curl -fsS -X POST "${auth[@]}" "$BASE_URL/buyer/wishlist/products/$TEST_PRODUCT_ID" >/dev/null
curl -fsS "${auth[@]}" "$BASE_URL/buyer/wishlist" | jq -e --arg id "$TEST_PRODUCT_ID" '[.[]|select((.productId|tostring)==$id)]|length==1' >/dev/null

echo "=== Status is wishlisted ==="
curl -fsS "${auth[@]}" "$BASE_URL/buyer/wishlist/products/$TEST_PRODUCT_ID/status" | jq -e '.wishlisted==true' >/dev/null

echo "=== Remove product ==="
curl -fsS -X DELETE "${auth[@]}" "$BASE_URL/buyer/wishlist/products/$TEST_PRODUCT_ID"
curl -fsS "${auth[@]}" "$BASE_URL/buyer/wishlist/products/$TEST_PRODUCT_ID/status" | jq -e '.wishlisted==false' >/dev/null

echo "Wishlist smoke test passed. Original wishlist state will be restored."
