#!/usr/bin/env bash
# End-to-end walkthrough against the four running services (needs curl).
set -uo pipefail
ID=http://localhost:8081; PTS=http://localhost:8082; CAT=http://localhost:8083; RED=http://localhost:8084
token() { curl -s -X POST "$ID/api/auth/login" -H 'Content-Type: application/json' -d "$1" \
          | grep -o '"accessToken":"[^"]*"' | cut -d'"' -f4; }
step() { printf '\n=== %s\n' "$1"; }

step "1. Guest logs in at identity-service"
GUEST=$(token '{"uid":"guest","password":"guest123"}')
echo "token: ${GUEST:0:40}..."

step "2. Points mall (catalog-service: its products + the balance from points-service)"
curl -s "$CAT/api/guest/guest/points-mall" -H "Authorization: Bearer $GUEST"; echo

step "3. Redeem P-001 with points only (saga: order → stock → points → paid)"
curl -s -X POST "$RED/api/guest/redemptions" -H "Authorization: Bearer $GUEST" -H 'Content-Type: application/json' \
     -d '{"uid":"guest","pid":"P-001","pmid":"PM-1","pointsUsed":500}'; echo

step "4. My points: balance 4500, a REDEEM record and a PAID order"
curl -s "$RED/api/guest/guest/my-points" -H "Authorization: Bearer $GUEST"; echo

step "5. Invalid payment is rejected before any order is created (400)"
curl -s -X POST "$RED/api/guest/redemptions" -H "Authorization: Bearer $GUEST" -H 'Content-Type: application/json' \
     -d '{"uid":"guest","pid":"P-006","pmid":"PM-1","pointsUsed":15000}'; echo

step "6. Manager logs in on the admin portal"
ADMIN=$(token '{"uid":"admin","password":"admin123","portal":"admin"}')
echo "token: ${ADMIN:0:40}..."

step "7. Deleting P-001 is blocked: catalog asks redemption for active orders (409)"
curl -s -X DELETE "$CAT/api/admin/products/P-001" -H "Authorization: Bearer $ADMIN"; echo

step "8. Manual points adjustment (UC5): points checks status at identity, then queues"
curl -s -X POST "$PTS/api/admin/points/adjustment" -H "Authorization: Bearer $ADMIN" -H 'Content-Type: application/json' \
     -d '{"uid":"guest","points":100,"reason":"demo"}'; echo
sleep 1
curl -s "$PTS/api/points/guest/account" -H "Authorization: Bearer $ADMIN"; echo

step "9. A guest cannot read someone else's data (403)"
curl -s "$PTS/api/points/admin/account" -H "Authorization: Bearer $GUEST"; echo
