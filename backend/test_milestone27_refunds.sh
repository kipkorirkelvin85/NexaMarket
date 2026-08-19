#!/usr/bin/env bash
set -euo pipefail

API_BASE="${API_BASE:-http://localhost:8080/api/v1}"
: "${BUYER_TOKEN:?BUYER_TOKEN is required}"
: "${ADMIN_TOKEN:?ADMIN_TOKEN is required}"
: "${REFUND_ORDER_ID:?REFUND_ORDER_ID is required}"
REFUND_AMOUNT="${REFUND_AMOUNT:-10.00}"

printf '\n=== Create buyer refund request ===\n'
REFUND_JSON="$(curl -sS -X POST \
  -H "Authorization: Bearer $BUYER_TOKEN" \
  -H 'Content-Type: application/json' \
  -d "{\"type\":\"REFUND\",\"reasonCode\":\"OTHER\",\"reasonDetails\":\"Milestone 27 smoke test\",\"requestedAmount\":$REFUND_AMOUNT,\"evidence\":[{\"evidenceType\":\"NOTE\",\"referenceUrl\":null,\"note\":\"Development smoke test\"}]}" \
  "$API_BASE/buyer/refunds/orders/$REFUND_ORDER_ID")"
printf '%s\n' "$REFUND_JSON" | python3 -m json.tool
REFUND_ID="$(printf '%s' "$REFUND_JSON" | python3 -c 'import sys,json; print(json.load(sys.stdin)["id"])')"
echo "REFUND_ID=$REFUND_ID"

printf '\n=== Admin review ===\n'
curl -sS -X POST \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"adminNote":"Milestone 27 review"}' \
  "$API_BASE/admin/refunds/$REFUND_ID/review" | python3 -m json.tool

printf '\n=== Admin approve ===\n'
curl -sS -X POST \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H 'Content-Type: application/json' \
  -d "{\"approvedAmount\":$REFUND_AMOUNT,\"adminNote\":\"Approved smoke-test refund\"}" \
  "$API_BASE/admin/refunds/$REFUND_ID/approve" | python3 -m json.tool

printf '\n=== Admin process ===\n'
curl -sS -X POST \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  "$API_BASE/admin/refunds/$REFUND_ID/process" | python3 -m json.tool

printf '\n=== Admin complete ===\n'
curl -sS -X POST \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H 'Content-Type: application/json' \
  -d "{\"provider\":\"MANUAL_TEST\",\"providerReference\":\"M27-REFUND-$REFUND_ID-$(date +%s)\",\"adminNote\":\"Development refund completion\"}" \
  "$API_BASE/admin/refunds/$REFUND_ID/complete" | python3 -m json.tool

printf '\n=== Buyer refund history ===\n'
curl -sS -H "Authorization: Bearer $BUYER_TOKEN" "$API_BASE/buyer/refunds" | python3 -m json.tool

printf '\nMilestone 27 refund smoke flow completed.\n'
