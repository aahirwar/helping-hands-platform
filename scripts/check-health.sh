#!/usr/bin/env bash
set -eo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"

cd "$ROOT_DIR"

echo "========================================================="
echo "   Checking Container Status                             "
echo "========================================================="
docker compose ps

echo ""
echo "========================================================="
echo "   Probing Microservices Endpoints                       "
echo "========================================================="

ENDPOINTS=(
  "API Gateway:8180:/actuator/health"
  "User Service:8181:/api/v1/health"
  "Need Management Service:8183:/api/v1/health"
  "Impact Service:8189:/api/v1/health"
)

for item in "${ENDPOINTS[@]}"; do
  NAME="${item%%:*}"
  REST="${item#*:}"
  PORT="${REST%%:*}"
  URI="${REST#*:}"
  
  URL="http://127.0.0.1:${PORT}${URI}"
  HTTP_STATUS=$(curl -s -o /dev/null -w "%{http_code}" "$URL" || echo "ERR")
  
  if [ "$HTTP_STATUS" = "200" ] || [ "$HTTP_STATUS" = "204" ]; then
    echo " [HTTP $HTTP_STATUS] $NAME -> $URL"
  else
    echo "❌ [HTTP $HTTP_STATUS] $NAME -> $URL"
  fi
done
