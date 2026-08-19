#!/usr/bin/env bash
set -euo pipefail

API_BASE="${API_BASE:-http://localhost:8080/api/v1}"
: "${ADMIN_TOKEN:?ADMIN_TOKEN is required}"

echo "=== Existing audit logs ==="
curl -sS -H "Authorization: Bearer $ADMIN_TOKEN" \
  "$API_BASE/admin/audit-logs" | python3 -m json.tool

echo
echo "=== Current platform fee ==="
FEE_JSON="$(curl -sS -H "Authorization: Bearer $ADMIN_TOKEN" "$API_BASE/admin/finance/platform-fee")"
printf '%s\n' "$FEE_JSON" | python3 -m json.tool
CURRENT_FEE="$(printf '%s' "$FEE_JSON" | python3 -c 'import sys,json; print(json.load(sys.stdin)["feePercent"])')"

echo
echo "=== Re-save same platform fee to create a safe audit record ==="
curl -sS -X PUT \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H "Content-Type: application/json" \
  -d "{\"feePercent\":$CURRENT_FEE}" \
  "$API_BASE/admin/finance/platform-fee" | python3 -m json.tool

echo
echo "=== PLATFORM_FEE_UPDATE audit records ==="
curl -sS -H "Authorization: Bearer $ADMIN_TOKEN" \
  "$API_BASE/admin/audit-logs?action=PLATFORM_FEE_UPDATE" | python3 -m json.tool

echo
echo "Milestone 28 audit smoke test completed."
