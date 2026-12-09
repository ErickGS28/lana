#!/usr/bin/env bash
# Actualiza en DuckDNS la IP del subdominio. Útil si la EC2 no tiene IP elástica (la IP cambia al reiniciar).
# Cron cada 5 min:  */5 * * * * /home/ec2-user/lana/infra/duckdns-update.sh >> /tmp/duckdns.log 2>&1
set -euo pipefail
cd "$(dirname "$0")"
set -a; source .env; set +a
# ip= vacío: DuckDNS usa la IP desde la que se hace la petición.
curl -fsS "https://www.duckdns.org/update?domains=${DUCKDNS_SUBDOMAIN}&token=${DUCKDNS_TOKEN}&ip="
echo