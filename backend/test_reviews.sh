#!/usr/bin/env bash
set -euo pipefail
BASE_URL="${BASE_URL:-http://localhost:8080/api/v1}"
: "${BUYER_TOKEN:?Set BUYER_TOKEN}"
: "${TEST_PRODUCT_ID:?Set TEST_PRODUCT_ID to a product this Buyer purchased in a DELIVERED seller order}"
command -v jq >/dev/null || { echo "jq is required" >&2; exit 1; }
auth=(-H "Authorization: Bearer ${BUYER_TOKEN}" -H "Content-Type: application/json")

eligibility="$(curl -fsS "${auth[@]}" "$BASE_URL/buyer/reviews/products/$TEST_PRODUCT_ID/eligibility")"
jq -e '.eligible == true' <<<"$eligibility" >/dev/null || { echo "TEST_PRODUCT_ID is not eligible for a verified review by this Buyer." >&2; exit 1; }
initial="$(curl -fsS "${auth[@]}" "$BASE_URL/buyer/reviews/products/$TEST_PRODUCT_ID/mine")"

cleanup(){
  curl -sS -X DELETE "${auth[@]}" "$BASE_URL/buyer/reviews/products/$TEST_PRODUCT_ID" >/dev/null || true
  if [[ "$(jq -r '.exists' <<<"$initial")" == "true" ]]; then
    restore="$(jq -c '{rating:.review.rating,reviewText:.review.reviewText}' <<<"$initial")"
    curl -sS -X POST "${auth[@]}" -d "$restore" "$BASE_URL/buyer/reviews/products/$TEST_PRODUCT_ID" >/dev/null || true
  fi
}
trap cleanup EXIT

# Begin from a clean review state while preserving anything that existed before the test.
if [[ "$(jq -r '.exists' <<<"$initial")" == "true" ]]; then
  curl -fsS -X DELETE "${auth[@]}" "$BASE_URL/buyer/reviews/products/$TEST_PRODUCT_ID" >/dev/null
fi

create_payload='{"rating":5,"reviewText":"TEST ONLY: verified review smoke-test entry."}'
echo "=== Create verified review ==="
created="$(curl -fsS -X POST "${auth[@]}" -d "$create_payload" "$BASE_URL/buyer/reviews/products/$TEST_PRODUCT_ID")"
jq -e '.verifiedPurchase == true and .rating == 5' <<<"$created" >/dev/null

echo "=== Duplicate review rejected ==="
code="$(curl -sS -o /tmp/nexamarket-review-duplicate.json -w '%{http_code}' -X POST "${auth[@]}" -d "$create_payload" "$BASE_URL/buyer/reviews/products/$TEST_PRODUCT_ID")"
[[ "$code" == "409" ]] || { echo "Expected duplicate review HTTP 409, got $code" >&2; exit 1; }

echo "=== Public review and summary ==="
curl -fsS "$BASE_URL/catalog/products/$TEST_PRODUCT_ID/reviews" | jq -e 'any(.[]; .verifiedPurchase == true and .reviewText == "TEST ONLY: verified review smoke-test entry.")' >/dev/null
curl -fsS "$BASE_URL/catalog/products/$TEST_PRODUCT_ID/reviews/summary" | jq -e '.reviewCount >= 1 and .averageRating >= 1' >/dev/null

echo "=== Update own review ==="
updated="$(curl -fsS -X PUT "${auth[@]}" -d '{"rating":4,"reviewText":"TEST ONLY: updated verified review smoke-test entry."}' "$BASE_URL/buyer/reviews/products/$TEST_PRODUCT_ID")"
jq -e '.rating == 4 and .verifiedPurchase == true' <<<"$updated" >/dev/null
curl -fsS "${auth[@]}" "$BASE_URL/buyer/reviews/products/$TEST_PRODUCT_ID/mine" | jq -e '.exists == true and .review.rating == 4' >/dev/null

echo "=== Delete own review ==="
curl -fsS -X DELETE "${auth[@]}" "$BASE_URL/buyer/reviews/products/$TEST_PRODUCT_ID" >/dev/null
curl -fsS "${auth[@]}" "$BASE_URL/buyer/reviews/products/$TEST_PRODUCT_ID/mine" | jq -e '.exists == false' >/dev/null

echo "Verified Reviews smoke test passed. Original review state will be restored."
