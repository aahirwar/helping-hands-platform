#!/usr/bin/env bash
set -eo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"

cd "$ROOT_DIR"

echo "========================================================="
echo "   Helping Hands Platform - Deployment on Ubuntu       "
echo "========================================================="

# 1. Ensure .env exists
if [ ! -f .env ]; then
  echo "⚠️  .env not found. Creating from .env.example..."
  cp .env.example .env
  echo " Please review and edit .env with real passwords before running in production."
fi

# 2. Build multi-module JAR artifacts
echo "⚙️  [1/4] Building JAR artifacts with Maven..."
mvn clean package -DskipTests

# 3. Start storage & database tier first
echo "🐘 [2/4] Starting PostgreSQL, Redis, and MinIO..."
docker compose up -d postgres redis minio

echo "⏳ Waiting for PostgreSQL to be healthy..."
until docker compose exec -T postgres pg_isready -U "${POSTGRES_USER:-postgres}" > /dev/null 2>&1; do
  sleep 2
done
echo " PostgreSQL is ready!"

# 4. Build and start all microservice containers
echo "🚀 [3/4] Building and launching microservices..."
docker compose up -d --build --remove-orphans

# 5. Health Check
echo "🔍 [4/4] Verifying services..."
sleep 5
bash "$SCRIPT_DIR/check-health.sh"

echo "========================================================="
echo "🎉 Helping Hands Platform is successfully deployed!"
echo "========================================================="
