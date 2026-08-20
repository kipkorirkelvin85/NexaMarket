#!/usr/bin/env bash
set -euo pipefail
BASE_URL="${BASE_URL:-http://localhost:8080/api/v1}"
: "${ADMIN_TOKEN:?Set ADMIN_TOKEN}"
command -v jq >/dev/null || { echo "jq is required" >&2; exit 1; }
auth=(-H "Authorization: Bearer ${ADMIN_TOKEN}")
echo "=== Finance oversight overview ==="
curl -fsS "${auth[@]}" "$BASE_URL/admin/finance/overview" | jq -e '.failedPayoutCount >= 0 and .failedSettlementCount >= 0 and .reversedCommissionCount >= 0' >/dev/null
echo "=== Wallet reconciliation ==="
curl -fsS "${auth[@]}" "$BASE_URL/admin/finance/wallets" | jq -e 'type=="array"' >/dev/null
echo "=== Existing finance collections ==="
payouts="$(curl -fsS "${auth[@]}" "$BASE_URL/admin/finance/payouts")"; jq -e 'type=="array"' <<<"$payouts" >/dev/null
settlements="$(curl -fsS "${auth[@]}" "$BASE_URL/admin/finance/settlements")"; jq -e 'type=="array"' <<<"$settlements" >/dev/null
commissions="$(curl -fsS "${auth[@]}" "$BASE_URL/admin/finance/commissions")"; jq -e 'type=="array"' <<<"$commissions" >/dev/null
if id="$(jq -r '.[0].id // empty' <<<"$payouts")"; [[ -n "$id" ]]; then curl -fsS "${auth[@]}" "$BASE_URL/admin/finance/payouts/$id" | jq -e '.id and (.events|type=="array")' >/dev/null; fi
if id="$(jq -r '.[0].id // empty' <<<"$settlements")"; [[ -n "$id" ]]; then curl -fsS "${auth[@]}" "$BASE_URL/admin/finance/settlements/$id" | jq -e '.id and (.events|type=="array") and .orderId' >/dev/null; fi
if id="$(jq -r '.[0].id // empty' <<<"$commissions")"; [[ -n "$id" ]]; then curl -fsS "${auth[@]}" "$BASE_URL/admin/finance/commissions/$id" | jq -e '.id and (.events|type=="array") and .orderId' >/dev/null; fi
echo "Finance oversight smoke test passed. No financial state was mutated."
