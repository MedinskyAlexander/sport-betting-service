#!/usr/bin/env bash
# Happy-path end-to-end test
# Tests the full flow: seed bets → publish event outcome → observe WON/LOST settlement
#
# Prerequisites:
#   docker compose up -d
#   mvn spring-boot:run  (separate terminal)

set -euo pipefail

BASE_URL="${BASE_URL:-http://localhost:8081}"

echo "=== Step 1: Seed bets for event 42 ==="

echo "--- Bet 1: User 1 bets on winner 7 (expects WON) ---"
curl -s -X POST "$BASE_URL/api/v1/bets" \
  -H "Content-Type: application/json" \
  -d '{
    "userId": 1,
    "eventId": 42,
    "eventMarketId": 100,
    "eventWinnerId": 7,
    "betAmount": 50.00
  }' | jq .

echo ""
echo "--- Bet 2: User 2 bets on winner 7 (expects WON) ---"
curl -s -X POST "$BASE_URL/api/v1/bets" \
  -H "Content-Type: application/json" \
  -d '{
    "userId": 2,
    "eventId": 42,
    "eventMarketId": 100,
    "eventWinnerId": 7,
    "betAmount": 120.00
  }' | jq .

echo ""
echo "--- Bet 3: User 3 bets on winner 3 (expects LOST) ---"
curl -s -X POST "$BASE_URL/api/v1/bets" \
  -H "Content-Type: application/json" \
  -d '{
    "userId": 3,
    "eventId": 42,
    "eventMarketId": 101,
    "eventWinnerId": 3,
    "betAmount": 25.00
  }' | jq .

echo ""
echo "=== Step 2: Publish event outcome (winner=7) ==="
curl -s -X POST "$BASE_URL/api/v1/events/outcome" \
  -H "Content-Type: application/json" \
  -d '{
    "eventId": 42,
    "eventName": "Manchester United vs Arsenal",
    "eventWinnerId": 7
  }' -o /dev/null -w "HTTP %{http_code}\n"

echo ""
echo "=== Done. Check service logs for: ==="
echo "  Bet 1 settled: WON"
echo "  Bet 2 settled: WON"
echo "  Bet 3 settled: LOST"
