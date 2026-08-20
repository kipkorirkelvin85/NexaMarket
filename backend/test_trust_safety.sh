#!/usr/bin/env bash
set -euo pipefail
API_BASE_URL="${API_BASE_URL:-http://localhost:8080/api/v1}"
: "${ADMIN_TOKEN:?Set ADMIN_TOKEN}" "${BUYER_TOKEN:?Set BUYER_TOKEN}" "${TEST_REPORTED_ENTITY_ID:?Set TEST_REPORTED_ENTITY_ID to a real Product, SellerOrder, Inquiry, Seller profile or Agent profile ID}"
TEST_REPORTED_ENTITY_TYPE="${TEST_REPORTED_ENTITY_TYPE:-PRODUCT}"
command -v jq >/dev/null || { echo "jq is required." >&2; exit 1; }
admin="Authorization: Bearer $ADMIN_TOKEN"; buyer="Authorization: Bearer $BUYER_TOKEN"
payload="$(jq -n --arg t "$TEST_REPORTED_ENTITY_TYPE" --arg id "$TEST_REPORTED_ENTITY_ID" '{reportedEntityType:$t,reportedEntityId:$id,reasonCode:"OTHER",description:"TEST ONLY: Trust and Safety smoke-test report for API workflow validation."}')"
report="$(curl --fail --silent --show-error -X POST -H "$buyer" -H 'Content-Type: application/json' -d "$payload" "$API_BASE_URL/safety/reports")"
report_id="$(jq -er '.id' <<<"$report")"; report_number="$(jq -er '.reportNumber' <<<"$report")"
curl --fail --silent --show-error -H "$buyer" "$API_BASE_URL/safety/reports/mine" | jq -e --arg n "$report_number" 'any(.[]; .reportNumber==$n)' >/dev/null
admin_reports="$(curl --fail --silent --show-error -H "$admin" "$API_BASE_URL/admin/trust-safety/reports")"
case_id="$(jq -er --arg n "$report_number" '.[] | select(.reportNumber==$n) | .caseId' <<<"$admin_reports")"
curl --fail --silent --show-error -H "$admin" "$API_BASE_URL/admin/trust-safety/cases/$case_id" | jq -e '.events | length > 0' >/dev/null
note='{"note":"TEST ONLY: beginning smoke-test review.","resolutionCode":null}'
curl --fail --silent --show-error -X PATCH -H "$admin" -H 'Content-Type: application/json' -d "$note" "$API_BASE_URL/admin/trust-safety/cases/$case_id/review" >/dev/null
dismiss='{"note":"TEST ONLY: dismissed after successful smoke-test validation.","resolutionCode":null}'
detail="$(curl --fail --silent --show-error -X PATCH -H "$admin" -H 'Content-Type: application/json' -d "$dismiss" "$API_BASE_URL/admin/trust-safety/cases/$case_id/dismiss")"
jq -e '.events | any(.eventType=="DISMISSED")' <<<"$detail" >/dev/null
curl --fail --silent --show-error -H "$admin" "$API_BASE_URL/admin/audit-logs?action=RISK_CASE_DISMISSED" | jq -e --arg id "$case_id" 'any(.[]; .entityId==$id)' >/dev/null
curl --fail --silent --show-error -H "$buyer" "$API_BASE_URL/notifications/recent" | jq -e --arg id "$report_id" 'any(.[]; .entityType=="SAFETY_REPORT" and .entityId==$id)' >/dev/null
for token_name in SELLER_TOKEN AGENT_TOKEN; do token="${!token_name:-}";[[ -z "$token" ]]&&continue;code="$(curl --silent --output /dev/null --write-out '%{http_code}' -H "Authorization: Bearer $token" "$API_BASE_URL/admin/trust-safety/cases/$case_id")";[[ "$code" == "403" ]]||{ echo "$token_name unexpectedly received HTTP $code for confidential case." >&2;exit 1;};done
echo "Trust & Safety smoke test passed: report $report_number, case $case_id."
