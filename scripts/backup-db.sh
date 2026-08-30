#!/usr/bin/env bash
set -eo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"

BACKUP_DIR="${ROOT_DIR}/backups/postgres"
TIMESTAMP=$(date +'%Y%m%d_%H%M%S')
RETENTION_DAYS=14

mkdir -p "$BACKUP_DIR"

if [ -f "$ROOT_DIR/.env" ]; then
  # export variables from .env
  set -a
  source "$ROOT_DIR/.env"
  set +a
fi

DB_USER="${POSTGRES_USER:-postgres}"
DB_NAME="${POSTGRES_DB:-helping_hands}"
BACKUP_FILE="${BACKUP_DIR}/${DB_NAME}_${TIMESTAMP}.sql.gz"

echo "🐘 Backing up database '${DB_NAME}' to ${BACKUP_FILE}..."
docker compose -f "$ROOT_DIR/docker-compose.yml" exec -T postgres \
  pg_dump -U "$DB_USER" "$DB_NAME" | gzip > "$BACKUP_FILE"

echo " Backup successfully created: $(du -h "$BACKUP_FILE" | cut -f1)"

echo "🧹 Cleaning backups older than ${RETENTION_DAYS} days..."
find "$BACKUP_DIR" -type f -name "*.sql.gz" -mtime +${RETENTION_DAYS} -delete

echo " Done."
