#!/usr/bin/env bash
set -euo pipefail
BASE_URL="${BASE_URL:-http://localhost:8080/api/v1}"
: "${ADMIN_TOKEN:?Set ADMIN_TOKEN}"
command -v jq >/dev/null || { echo "jq is required" >&2; exit 1; }
auth=(-H "Authorization: Bearer ${ADMIN_TOKEN}" -H "Content-Type: application/json")

echo "=== Public marketplace settings ==="
public="$(curl -fsS "$BASE_URL/marketplace/settings")"
jq -e '.orderingEnabled != null and .minimumAgentPayout >= 0' <<<"$public" >/dev/null

echo "=== Admin marketplace settings ==="
current="$(curl -fsS "${auth[@]}" "$BASE_URL/admin/settings/marketplace")"
jq -e '.orderingEnabled != null and .sellerRegistrationEnabled != null and .agentRegistrationEnabled != null and .productSubmissionsEnabled != null and .maintenanceMode != null' <<<"$current" >/dev/null

echo "=== Re-save identical settings (no behavior change) ==="
payload="$(jq '{minimumAgentPayout,orderingEnabled,sellerRegistrationEnabled,agentRegistrationEnabled,productSubmissionsEnabled,maintenanceMode,supportEmail,supportPhone,buyerSupportMessage}' <<<"$current")"
after="$(curl -fsS -X PUT "${auth[@]}" -d "$payload" "$BASE_URL/admin/settings/marketplace")"
jq -e --argjson before "$current" '.minimumAgentPayout == $before.minimumAgentPayout and .orderingEnabled == $before.orderingEnabled and .maintenanceMode == $before.maintenanceMode' <<<"$after" >/dev/null

echo "=== Existing platform fee remains available ==="
curl -fsS "${auth[@]}" "$BASE_URL/admin/finance/platform-fee" | jq -e '.feePercent >= 0' >/dev/null

echo "=== Audit record exists ==="
curl -fsS "${auth[@]}" "$BASE_URL/admin/audit-logs?action=MARKETPLACE_SETTINGS_UPDATE" | jq -e 'length > 0' >/dev/null

echo "Marketplace Settings smoke test passed. Existing behavior was preserved."
