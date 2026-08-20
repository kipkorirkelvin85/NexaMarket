#!/usr/bin/env bash
set -euo pipefail

API_BASE_URL="${API_BASE_URL:-http://localhost:8080/api/v1}"
TO_DATE="${TO_DATE:-$(date -u +%F)}"
FROM_DATE="${FROM_DATE:-$(date -u -d '29 days ago' +%F)}"

if [[ -z "${ADMIN_TOKEN:-}" ]]; then
  echo "ADMIN_TOKEN is required." >&2
  exit 1
fi

request() {
  local path="$1"
  local token="$2"
  curl --fail --silent --show-error \
    -H "Authorization: Bearer ${token}" \
    "${API_BASE_URL}${path}?from=${FROM_DATE}&to=${TO_DATE}"
}

ADMIN_JSON="$(request '/admin/analytics' "$ADMIN_TOKEN")"
python3 -c '
import json, sys
d=json.load(sys.stdin)
print("Admin analytics")
print("  GMV:", d["gmv"]["currentValue"])
print("  Platform revenue:", d["platformRevenue"]["currentValue"])
print("  Orders:", d["orders"]["currentValue"])
print("  Delivery rate:", d["deliverySuccessRate"]["currentValue"])
print("  Categories:", len(d["salesByCategory"]))
print("  Refund requests:", d["refunds"]["requests"])
print("  Referral clicks:", d["agentNetwork"]["referralClicks"])
' <<<"$ADMIN_JSON"

if [[ -n "${SELLER_TOKEN:-}" ]]; then
  request '/seller/analytics' "$SELLER_TOKEN" | python3 -c 'import json,sys; d=json.load(sys.stdin); print("Seller analytics orders:",d["summary"]["orders"])'
fi

if [[ -n "${AGENT_TOKEN:-}" ]]; then
  request '/agent/performance' "$AGENT_TOKEN" | python3 -c 'import json,sys; d=json.load(sys.stdin); print("Agent performance clicks:",d["summary"]["referralClicks"])'
fi
