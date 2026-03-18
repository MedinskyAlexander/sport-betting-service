#!/usr/bin/env bash
# Validation error tests
# Every request below must return HTTP 400 Bad Request.
#
# Prerequisites:
#   docker compose up -d
#   mvn spring-boot:run  (separate terminal)

set -euo pipefail

BASE_URL="${BASE_URL:-http://localhost:8081}"

echo "=== POST /api/v1/events/outcome — missing eventId ==="
curl -s -X POST "$BASE_URL/api/v1/events/outcome" \
  -H "Content-Type: application/json" \
  -d '{
    "eventName": "Test Event",
    "eventWinnerId": 7
  }' | jq .

echo ""
echo "=== POST /api/v1/events/outcome — blank eventName ==="
curl -s -X POST "$BASE_URL/api/v1/events/outcome" \
  -H "Content-Type: application/json" \
  -d '{
    "eventId": 42,
    "eventName": "",
    "eventWinnerId": 7
  }' | jq .

echo ""
echo "=== POST /api/v1/events/outcome — missing eventWinnerId ==="
curl -s -X POST "$BASE_URL/api/v1/events/outcome" \
  -H "Content-Type: application/json" \
  -d '{
    "eventId": 42,
    "eventName": "Test Event"
  }' | jq .

echo ""
echo "=== POST /api/v1/bets — negative betAmount ==="
curl -s -X POST "$BASE_URL/api/v1/bets" \
  -H "Content-Type: application/json" \
  -d '{
    "userId": 1,
    "eventId": 42,
    "eventMarketId": 100,
    "eventWinnerId": 7,
    "betAmount": -10.00
  }' | jq .

echo ""
echo "=== POST /api/v1/bets — missing userId ==="
curl -s -X POST "$BASE_URL/api/v1/bets" \
  -H "Content-Type: application/json" \
  -d '{
    "eventId": 42,
    "eventMarketId": 100,
    "eventWinnerId": 7,
    "betAmount": 50.00
  }' | jq .

echo ""
echo "=== All responses above must be HTTP 400 ==="
