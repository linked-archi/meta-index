#!/bin/bash
# ──────────────────────────────────────────────────────────────
# setup-goatcounter.sh — Deploy GoatCounter on the same droplet
#
# GoatCounter is a cookie-free, privacy-respecting web analytics
# tool. Single binary, SQLite-backed, minimal resource usage.
#
# This script:
#   1. Downloads the latest GoatCounter binary
#   2. Creates a systemd service
#   3. Sets up nginx reverse proxy at stats.linked.archi
#
# Prerequisites:
#   - Root/sudo access on the server
#   - DNS A record: stats.linked.archi → server IP
#   - certbot installed (for HTTPS)
#
# Usage, on the server:
#   sudo GOATCOUNTER_EMAIL=<the first user's address> bash setup-goatcounter.sh
# ──────────────────────────────────────────────────────────────
set -e

GOATCOUNTER_VERSION="v2.5.0"
INSTALL_DIR="/opt/goatcounter"
DATA_DIR="/var/lib/goatcounter"
DOMAIN="stats.linked.archi"
EMAIL="${GOATCOUNTER_EMAIL:?set GOATCOUNTER_EMAIL to the address of the service's first user}"

echo "── Installing GoatCounter ${GOATCOUNTER_VERSION} ──"

# 1. Download binary
mkdir -p "$INSTALL_DIR"
curl -L "https://github.com/arp242/goatcounter/releases/download/${GOATCOUNTER_VERSION}/goatcounter-${GOATCOUNTER_VERSION}-linux-amd64.gz" \
  | gunzip > "$INSTALL_DIR/goatcounter"
chmod +x "$INSTALL_DIR/goatcounter"

# 2. Create data directory
mkdir -p "$DATA_DIR"

# 3. Create the site database
"$INSTALL_DIR/goatcounter" db create site \
  -vhost "$DOMAIN" \
  -db "sqlite+$DATA_DIR/goatcounter.db" \
  -user.email "$EMAIL" \
  2>/dev/null || echo "  (site may already exist)"

# 4. Create systemd service
cat > /etc/systemd/system/goatcounter.service <<EOF
[Unit]
Description=GoatCounter Analytics
After=network.target

[Service]
Type=simple
User=www-data
Group=www-data
ExecStart=$INSTALL_DIR/goatcounter serve \
  -listen localhost:8081 \
  -tls none \
  -db sqlite+$DATA_DIR/goatcounter.db \
  -automigrate
Restart=always
RestartSec=5

[Install]
WantedBy=multi-user.target
EOF

chown -R www-data:www-data "$DATA_DIR"
systemctl daemon-reload
systemctl enable goatcounter
systemctl start goatcounter

echo "  ✓ GoatCounter running on localhost:8081"

# 5. Create nginx config for stats subdomain
cat > /etc/nginx/sites-available/stats.linked.archi <<EOF
server {
    listen 80;
    server_name $DOMAIN;
    return 301 https://\$host\$request_uri;
}

server {
    listen 443 ssl http2;
    server_name $DOMAIN;

    # SSL managed by certbot (run: certbot --nginx -d $DOMAIN)
    # ssl_certificate     /etc/letsencrypt/live/$DOMAIN/fullchain.pem;
    # ssl_certificate_key /etc/letsencrypt/live/$DOMAIN/privkey.pem;

    location / {
        proxy_pass http://localhost:8081;
        proxy_set_header Host \$host;
        proxy_set_header X-Real-IP \$remote_addr;
        proxy_set_header X-Forwarded-For \$proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto \$scheme;
    }
}
EOF

ln -sf /etc/nginx/sites-available/stats.linked.archi /etc/nginx/sites-enabled/
nginx -t && systemctl reload nginx

echo ""
echo "── Done ──"
echo ""
echo "Next steps:"
echo "  1. Point DNS: stats.linked.archi → $(curl -s ifconfig.me)"
echo "  2. Get SSL:   certbot --nginx -d $DOMAIN"
echo "  3. Open:      https://$DOMAIN"
echo "  4. Log in with $EMAIL to set your password"
echo ""
echo "The analytics script on meta.linked.archi will start"
echo "sending pageviews automatically once stats.linked.archi resolves."
