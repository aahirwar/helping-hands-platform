# Helping Hands Platform - Ubuntu Deployment Guide

This guide walks through deploying all Helping Hands Platform microservices, PostgreSQL, Redis, MinIO, and Nginx with SSL on an Ubuntu server using Docker and Docker Compose.

---

## 1. Prerequisites on Ubuntu Host

```bash
# Update Ubuntu packages
sudo apt update && sudo apt upgrade -y
sudo apt install -y git curl wget ufw jq nginx certbot python3-certbot-nginx

# Configure UFW firewall
sudo ufw default deny incoming
sudo ufw default allow outgoing
sudo ufw allow 22/tcp
sudo ufw allow 80/tcp
sudo ufw allow 443/tcp
sudo ufw --force enable

# Install Docker and Docker Compose Plugin
curl -fsSL https://get.docker.com | sudo sh
sudo usermod -aG docker $USER
newgrp docker
```

---

## 2. Quick Start Deployment

```bash
# 1. Clone repository to server
sudo mkdir -p /opt/helping-hands
sudo chown -R $USER:$USER /opt/helping-hands
cd /opt/helping-hands
git clone <YOUR_GIT_REPOSITORY_URL> .

# 2. Copy and configure .env
cp .env.example .env
nano .env

# 3. Run automated deployment
./scripts/deploy.sh
```

---

## 3. Microservice & Port Matrix

| Service | Container Name | Internal Port | Exposed Port | Purpose |
| :--- | :--- | :--- | :--- | :--- |
| **PostgreSQL** | `hh-postgres` | 5432 | `127.0.0.1:5432` | Relational Storage |
| **Redis** | `hh-redis` | 6379 | `127.0.0.1:6379` | In-memory Cache / Queues |
| **MinIO** | `hh-minio` | 9000 / 9001 | `127.0.0.1:9000, 9001` | Evidence Object Storage |
| **API Gateway** | `hh-api-gateway` | 8180 | `8180` | Public Ingress / Routing |
| **User Service** | `hh-user-service` | 8181 | `127.0.0.1:8181` | Identity, Auth & KYC |
| **Need Management** | `hh-need-management-service` | 8183 | `127.0.0.1:8183` | Need Requests Lifecycle |
| **Verification Service** | `hh-verification-service` | 8184 | `127.0.0.1:8184` | Helper & Need Verifications |
| **Matching Engine** | `hh-matching-engine` | 8185 | `127.0.0.1:8185` | AI / Locality Matchmaker |
| **Trust & Fraud** | `hh-trust-fraud-service` | 8186 | `127.0.0.1:8186` | Trust Scores & Anomaly Detect |
| **Fulfillment Service** | `hh-fulfillment-service` | 8187 | `127.0.0.1:8187` | Proofs & Deliveries |
| **Notification Service** | `hh-notification-service` | 8188 | `127.0.0.1:8188` | Alerts & Messages |
| **Impact Service** | `hh-impact-service` | 8189 | `127.0.0.1:8189` | Metrics, Reports & Goals |

---

## 4. Nginx Reverse Proxy & Let's Encrypt SSL

1. Copy the Nginx configuration:
```bash
sudo cp infra/nginx/helpinghands.conf /etc/nginx/sites-available/helpinghands.conf
sudo ln -s /etc/nginx/sites-available/helpinghands.conf /etc/nginx/sites-enabled/
sudo rm -f /etc/nginx/sites-enabled/default
```

2. Replace the domain in `/etc/nginx/sites-available/helpinghands.conf` with your domain:
```bash
sudo sed -i 's/api.helpinghands.example.org/YOUR_DOMAIN.COM/g' /etc/nginx/sites-available/helpinghands.conf
```

3. Test and reload Nginx:
```bash
sudo nginx -t
sudo systemctl restart nginx
```

4. Provision free Let's Encrypt SSL:
```bash
sudo certbot --nginx -d YOUR_DOMAIN.COM
```

---

## 5. Operations & Maintenance

### Checking Health
```bash
./scripts/check-health.sh
```

### Viewing Logs
```bash
# Aggregated logs
docker compose logs -f --tail 100

# Individual service log
docker compose logs -f api-gateway
docker compose logs -f impact-service
docker compose logs -f postgres
```

### Database Backups
```bash
# Run manual backup
./scripts/backup-db.sh

# Automate daily backups at 03:00 via Cron
crontab -e
# Add: 0 3 * * * /opt/helping-hands/scripts/backup-db.sh >> /var/log/hh-backup.log 2>&1
```

### Updating a Single Service (Zero Downtime for Others)
```bash
git pull origin main
mvn clean package -pl backend/impact-service -am -DskipTests
docker compose up -d --build --no-deps impact-service
```
