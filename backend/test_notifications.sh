#!/usr/bin/env bash
set -euo pipefail

API_BASE_URL="${API_BASE_URL:-http://localhost:8080/api/v1}"

if ! command -v jq >/dev/null 2>&1; then
  echo "jq is required to run the notification smoke test." >&2
  exit 1
fi

tested=0
for role in ADMIN BUYER SELLER AGENT; do
  token_var="${role}_TOKEN"
  token="${!token_var:-}"
  if [[ -z "$token" ]]; then
    echo "Skipping $role: $token_var is not set."
    continue
  fi
  tested=$((tested + 1))
  auth_header="Authorization: Bearer $token"
  echo "Testing $role notifications"

  before_json="$(curl --fail --silent --show-error -H "$auth_header" "$API_BASE_URL/notifications/unread-count")"
  before="$(jq -er '.count' <<<"$before_json")"
  recent="$(curl --fail --silent --show-error -H "$auth_header" "$API_BASE_URL/notifications/recent")"
  curl --fail --silent --show-error -H "$auth_header" "$API_BASE_URL/notifications?page=0&size=20" | jq -e '.content | type == "array"' >/dev/null

  first_unread="$(jq -r '[.[] | select(.read == false)][0].id // empty' <<<"$recent")"
  if [[ -n "$first_unread" ]]; then
    curl --fail --silent --show-error -X PATCH -H "$auth_header" "$API_BASE_URL/notifications/$first_unread/read" >/dev/null
    after_one="$(curl --fail --silent --show-error -H "$auth_header" "$API_BASE_URL/notifications/unread-count" | jq -er '.count')"
    if (( after_one >= before )); then
      echo "$role unread count did not decrease after marking notification $first_unread read." >&2
      exit 1
    fi
  fi

  curl --fail --silent --show-error -X PATCH -H "$auth_header" "$API_BASE_URL/notifications/read-all" >/dev/null
  final_count="$(curl --fail --silent --show-error -H "$auth_header" "$API_BASE_URL/notifications/unread-count" | jq -er '.count')"
  [[ "$final_count" == "0" ]] || { echo "$role unread count is $final_count after mark-all." >&2; exit 1; }
done

if (( tested == 0 )); then
  echo "Set one or more of ADMIN_TOKEN, BUYER_TOKEN, SELLER_TOKEN, or AGENT_TOKEN." >&2
  exit 2
fi

echo "Notification API smoke test passed for $tested role(s)."
echo "To create a real notification safely, submit a buyer inquiry to an active product or have an admin verify a pending Seller/Agent profile, then rerun this script with the recipient token."
