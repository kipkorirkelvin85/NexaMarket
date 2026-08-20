#!/usr/bin/env bash
set -euo pipefail
BASE_URL="${BASE_URL:-http://localhost:8080/api/v1}"
: "${ADMIN_TOKEN:?Set ADMIN_TOKEN}"
command -v jq >/dev/null || { echo "jq is required" >&2; exit 1; }
USER_IDS=(4 10 11 12)
for id in "${USER_IDS[@]}"; do
  echo "=== Queue email test for user $id ==="
  curl -fsS -X POST \
    -H "Authorization: Bearer $ADMIN_TOKEN" \
    "$BASE_URL/admin/mail/test/$id" | jq .
done
echo "Email test notifications were created. Check all four Gmail inboxes (including Spam) for subject: NexaMarket - Email delivery test"
