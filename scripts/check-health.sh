#!/usr/bin/env bash
set -eo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"

cd "$ROOT_DIR"

echo "========================================================="
echo "   Checking Container Status                             "
echo "========================================================="
if command -v docker >/dev/null 2>&1 && docker compose version >/dev/null 2>&1; then
  docker compose ps
else
  echo "Docker / Docker Compose not found or not running."
fi

echo ""
echo "========================================================="
echo "   Probing Microservices Endpoints                       "
echo "========================================================="

ENDPOINTS=(
  "API Gateway:8180:/api/v1/health"
  "User Service:8181:/api/v1/health"
  "Need Management Service:8183:/api/v1/health"
  "Verification Service:8184:/api/v1/health"
  "Matching Engine:8185:/api/v1/health"
  "Trust & Fraud Service:8186:/api/v1/health"
  "Fulfillment Service:8187:/api/v1/health"
  "Notification Service:8188:/api/v1/health"
  "Impact Service:8189:/api/v1/health"
)

ALL_HEALTHY=true

for item in "${ENDPOINTS[@]}"; do
  NAME="${item%%:*}"
  REST="${item#*:}"
  PORT="${REST%%:*}"
  URI="${REST#*:}"
  
  URL="http://127.0.0.1:${PORT}${URI}"
  HTTP_STATUS=$(curl -s -o /dev/null -w "%{http_code}" --connect-timeout 2 "$URL" || echo "ERR")
  
  if [ "$HTTP_STATUS" = "200" ] || [ "$HTTP_STATUS" = "204" ]; then
    printf "  %-30s [HTTP %s] -> %s\n" "$NAME" "$HTTP_STATUS" "$URL"
  else
    printf "  %-30s [HTTP %s] -> %s\n" "$NAME" "$HTTP_STATUS" "$URL"
    ALL_HEALTHY=false
  fi
done

echo ""
if [ "$ALL_HEALTHY" = true ]; then
  echo "All microservices are healthy!"
  exit 0
else
  echo "Some microservices are not responding or returned errors."
  exit 1
fi
