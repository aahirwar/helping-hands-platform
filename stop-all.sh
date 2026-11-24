#!/usr/bin/env bash
# ==============================================================================
# Helping Hands Platform - Stop All Services
# ==============================================================================
set -eo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$SCRIPT_DIR"

cd "$ROOT_DIR"

CLEAN_FLAG=""

for arg in "$@"; do
  case "$arg" in
    --clean|-v)
      CLEAN_FLAG="-v"
      ;;
    -h|--help)
      echo "Usage: ./stop-all.sh [--clean]"
      echo "  --clean, -v   Remove named volumes (reset database & storage)"
      exit 0
      ;;
  esac
done

echo "🛑 Stopping all Helping Hands Platform containers..."
docker compose down $CLEAN_FLAG
echo "✅ All platform containers stopped successfully."
