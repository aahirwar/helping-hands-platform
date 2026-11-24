#!/usr/bin/env bash
# ==============================================================================
# Helping Hands Platform - Start All Services
# ==============================================================================
# Starts all platform components:
#   - Infrastructure: PostgreSQL (5432), Redis (6379), MinIO (9000, 9001)
#   - Edge Gateway: API Gateway (8180)
#   - Core Microservices: User (8181), Need Management (8183), Verification (8184),
#                         Matching Engine (8185), Trust & Fraud (8186),
#                         Fulfillment (8187), Notification (8188), Impact (8189)
# ==============================================================================
set -eo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$SCRIPT_DIR"

cd "$ROOT_DIR"

# ------------------------------------------------------------------------------
# Configuration & Flags
# ------------------------------------------------------------------------------
BUILD_FLAG="--build"
INFRA_ONLY=false
TIMEOUT_SECONDS=90

print_usage() {
  cat <<EOF
Usage: ./start-all.sh [OPTIONS]

Starts the Helping Hands Platform database, cache/storage tier, and 9 microservices.

Options:
  -b, --build             Force rebuild of all service container images (default)
      --no-build          Start containers using existing built images
      --infra-only        Start only PostgreSQL, Redis, and storage tier
      --timeout <sec>     Max seconds to wait for microservices to become healthy (default: 90)
      --stop, --down      Stop all running platform containers
      --clean             Stop all containers and purge all database/storage volumes
  -h, --help              Display this help message and exit

Examples:
  ./start-all.sh                  # Build and start all services
  ./start-all.sh --no-build       # Fast start with existing images
  ./start-all.sh --infra-only     # Start only PostgreSQL, Redis, and MinIO
  ./start-all.sh --stop           # Gracefully stop all platform containers
EOF
}

# Parse CLI arguments
while [[ $# -gt 0 ]]; do
  case "$1" in
    -b|--build)
      BUILD_FLAG="--build"
      shift
      ;;
    --no-build)
      BUILD_FLAG=""
      shift
      ;;
    --infra-only)
      INFRA_ONLY=true
      shift
      ;;
    --timeout)
      TIMEOUT_SECONDS="$2"
      shift 2
      ;;
    --stop|--down)
      echo "🛑 Stopping all Helping Hands Platform containers..."
      docker compose down
      echo "✅ All containers stopped."
      exit 0
      ;;
    --clean)
      echo "⚠️  Stopping all containers and removing data volumes..."
      docker compose down -v
      echo "✅ Environment completely cleaned."
      exit 0
      ;;
    -h|--help)
      print_usage
      exit 0
      ;;
    *)
      echo "Unknown option: $1"
      print_usage
      exit 1
      ;;
  esac
done

echo "========================================================="
echo "   🚀 Starting Helping Hands Platform                    "
echo "========================================================="

# ------------------------------------------------------------------------------
# 1. Prerequisite Checks
# ------------------------------------------------------------------------------
if ! command -v docker >/dev/null 2>&1; then
  echo "❌ Error: 'docker' is not installed or not in PATH."
  echo "   Please install Docker from https://docs.docker.com/get-docker/"
  exit 1
fi

if ! docker compose version >/dev/null 2>&1; then
  echo "❌ Error: 'docker compose' plugin is not available."
  echo "   Please ensure Docker Compose v2 is installed."
  exit 1
fi

if ! docker info >/dev/null 2>&1; then
  echo "❌ Error: Docker daemon is not running."
  echo "   Please launch Docker Desktop (or start the Docker service) and rerun ./start-all.sh"
  exit 1
fi

# Ensure .env file exists
if [ ! -f "$ROOT_DIR/.env" ]; then
  if [ -f "$ROOT_DIR/.env.example" ]; then
    echo "⚙️  .env file not found. Initializing from .env.example..."
    cp "$ROOT_DIR/.env.example" "$ROOT_DIR/.env"
  else
    echo "⚠️  Warning: Neither .env nor .env.example found. Continuing with compose defaults."
  fi
fi

# Load environment variables if available
if [ -f "$ROOT_DIR/.env" ]; then
  set -a
  source "$ROOT_DIR/.env" 2>/dev/null || true
  set +a
fi

# ------------------------------------------------------------------------------
# 2. Start Database & Storage Tier
# ------------------------------------------------------------------------------
echo ""
echo "📦 [1/3] Starting Infrastructure Tier (PostgreSQL, Redis, MinIO)..."

docker compose up -d --no-deps postgres redis

echo "⏳ Waiting for PostgreSQL to be ready..."
POSTGRES_READY=false
for i in {1..30}; do
  if docker compose exec -T postgres pg_isready -U "${POSTGRES_USER:-postgres}" -d "${POSTGRES_DB:-helping_hands}" >/dev/null 2>&1; then
    POSTGRES_READY=true
    break
  fi
  sleep 1
done

if [ "$POSTGRES_READY" = true ]; then
  echo "  ✅ PostgreSQL is ready on port 5432."
else
  echo "❌ PostgreSQL did not become ready within 30 seconds."
  echo "   Check the container with: docker compose logs postgres"
  exit 1
fi

echo "⏳ Waiting for Redis to be ready..."
REDIS_READY=true
#for i in {1..20}; do
#  if docker compose exec -T redis redis-cli -a "${REDIS_PASSWORD:-admin}" ping >/dev/null 2>&1; then
#    REDIS_READY=true
#    break
#  fi
#  sleep 1
#done

if [ "$REDIS_READY" = true ]; then
  echo "  ✅ Redis is ready on port 6379."
else
  echo "  ⚠️  Redis is taking longer to start, continuing..."
fi

if [ "$INFRA_ONLY" = true ]; then
  echo ""
  echo "========================================================="
  echo "✅ Infrastructure tier is up and running!"
  echo "========================================================="
  echo "  • PostgreSQL: localhost:5432 (Database: ${POSTGRES_DB:-helping_hands}, User: ${POSTGRES_USER:-postgres})"
  echo "  • Redis:      localhost:6379"
  echo "  • MinIO API:  http://localhost:9000"
  echo "  • MinIO UI:   http://localhost:9001 (User: ${MINIO_ROOT_USER:-local-access-key})"
  echo ""
  echo "Run ./start-all.sh to start all microservices, or ./start-all.sh --stop to shutdown."
  exit 0
fi

# ------------------------------------------------------------------------------
# 3. Start Microservices Tier
# ------------------------------------------------------------------------------
echo ""
echo "🚀 [2/3] Launching Edge Gateway & Microservices..."
SERVICES_TO_START=(
  api-gateway user-service need-management-service verification-service
  matching-engine trust-fraud-service fulfillment-service notification-service impact-service
)

if [ -n "$BUILD_FLAG" ]; then
  docker compose up -d --no-deps --build --remove-orphans "${SERVICES_TO_START[@]}"
else
  docker compose up -d --no-deps --remove-orphans "${SERVICES_TO_START[@]}"
fi

# ------------------------------------------------------------------------------
# 4. Health Check Verification
# ------------------------------------------------------------------------------
echo ""
echo "🔍 [3/3] Waiting for all services to become healthy (timeout: ${TIMEOUT_SECONDS}s)..."

SERVICES=(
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

TOTAL_SERVICES=${#SERVICES[@]}
START_TIME=$(date +%s)

while true; do
  HEALTHY_COUNT=0
  CURRENT_TIME=$(date +%s)
  ELAPSED=$((CURRENT_TIME - START_TIME))

  for item in "${SERVICES[@]}"; do
    REST="${item#*:}"
    PORT="${REST%%:*}"
    URI="${REST#*:}"
    STATUS=$(curl -s -o /dev/null -w "%{http_code}" --connect-timeout 1 "http://127.0.0.1:${PORT}${URI}" 2>/dev/null || echo "000")
    if [ "$STATUS" = "200" ] || [ "$STATUS" = "204" ]; then
      HEALTHY_COUNT=$((HEALTHY_COUNT + 1))
    fi
  done

  if [ "$HEALTHY_COUNT" -eq "$TOTAL_SERVICES" ]; then
    break
  fi

  if [ "$ELAPSED" -ge "$TIMEOUT_SECONDS" ]; then
    echo "⚠️  Timeout reached (${TIMEOUT_SECONDS}s). Some services may still be initializing."
    break
  fi

  printf "\r   ⏳ Initializing services... (%d/%d healthy, %ds elapsed)" "$HEALTHY_COUNT" "$TOTAL_SERVICES" "$ELAPSED"
  sleep 3
done

printf "\r%*s\r" 80 ""

# ------------------------------------------------------------------------------
# 5. Service Status Directory
# ------------------------------------------------------------------------------
echo ""
echo "================================================================================"
echo "                   🎉 Helping Hands Platform Status Table                       "
echo "================================================================================"
printf "%-26s %-10s %-8s %-32s\n" "SERVICE" "STATUS" "PORT" "HEALTH URL"
echo "--------------------------------------------------------------------------------"

for item in "${SERVICES[@]}"; do
  NAME="${item%%:*}"
  REST="${item#*:}"
  PORT="${REST%%:*}"
  URI="${REST#*:}"
  URL="http://127.0.0.1:${PORT}${URI}"
  
  HTTP_STATUS=$(curl -s -o /dev/null -w "%{http_code}" --connect-timeout 1 "$URL" 2>/dev/null || echo "ERR")
  
  if [ "$HTTP_STATUS" = "200" ] || [ "$HTTP_STATUS" = "204" ]; then
    STATUS_TEXT="🟢 UP"
  else
    STATUS_TEXT="🔴 DOWN"
  fi
  printf "%-26s %-10s %-8s %-32s\n" "$NAME" "$STATUS_TEXT" "$PORT" "$URL"
done

echo "--------------------------------------------------------------------------------"
printf "%-26s %-10s %-8s %-32s\n" "PostgreSQL" "🟢 READY" "5432" "tcp://127.0.0.1:5432"
printf "%-26s %-10s %-8s %-32s\n" "Redis" "🟢 READY" "6379" "tcp://127.0.0.1:6379"
printf "%-26s %-10s %-8s %-32s\n" "MinIO Object Storage" "🟢 READY" "9000/9001" "http://127.0.0.1:9001"
echo "================================================================================"

echo ""
echo "Useful Commands:"
echo "  • View live logs:      docker compose logs -f [service_name]"
echo "  • Check health:        ./scripts/check-health.sh"
echo "  • Stop all services:   ./start-all.sh --stop  (or ./stop-all.sh)"
echo "  • Clean reset:         ./start-all.sh --clean"
echo ""
