#!/usr/bin/env bash
# No-match path test
# Publishes an event outcome for an eventId that has no bets in the database.
# Expects a WARN log and no RocketMQ messages sent.
#
# Prerequisites:
#   docker compose up -d
#   mvn spring-boot:run  (separate terminal)

set -euo pipefail

BASE_URL="${BASE_URL:-http://localhost:8081}"

echo "=== Publish outcome for event 999 (no bets seeded) ==="
curl -s -X POST "$BASE_URL/api/v1/events/outcome" \
  -H "Content-Type: application/json" \
  -d '{
    "eventId": 999,
    "eventName": "Real Madrid vs Bayern",
    "eventWinnerId": 1
  }' -o /dev/null -w "HTTP %{http_code}\n"

echo ""
echo "=== Done. Check service logs for: ==="
echo "  WARN EventOutcomeListener : No bets found for eventId=999"
