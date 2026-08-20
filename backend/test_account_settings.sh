#!/usr/bin/env bash
set -euo pipefail
BASE_URL="${BASE_URL:-http://localhost:8080/api/v1}"
: "${BUYER_TOKEN:?Set BUYER_TOKEN}"
command -v jq >/dev/null || { echo "jq is required" >&2; exit 1; }
auth=(-H "Authorization: Bearer ${BUYER_TOKEN}" -H "Content-Type: application/json")

echo "=== Read current account ==="
current="$(curl -fsS "${auth[@]}" "$BASE_URL/auth/me")"
jq -e '.id and .email and .firstName and .lastName' <<<"$current" >/dev/null

echo "=== Re-save identical account data ==="
payload="$(jq -c '{firstName,lastName,phoneNumber}' <<<"$current")"
after="$(curl -fsS -X PATCH "${auth[@]}" -d "$payload" "$BASE_URL/account")"
jq -e --argjson before "$current" '.firstName==$before.firstName and .lastName==$before.lastName and .phoneNumber==$before.phoneNumber and .email==$before.email' <<<"$after" >/dev/null

echo "Account Settings smoke test passed. Password was not mutated."
