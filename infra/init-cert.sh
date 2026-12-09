#!/usr/bin/env bash
# Primera emisión del certificado SSL (Let's Encrypt) para el dominio de infra/.env.
# Ejecutar UNA vez en la EC2, dentro de infra/:  bash init-cert.sh
# Requisitos: el dominio DuckDNS ya apunta a la IP de la EC2 y el puerto 80 está abierto en el Security Group.
#
# Por qué es así: Nginx no arranca sin certificado, y Let's Encrypt necesita que Nginx responda en el puerto 80.
# Solución: se crea un certificado temporal, se arranca Nginx, se pide el real y se recarga.
set -euo pipefail
cd "$(dirname "$0")"
set -a; source .env; set +a

CONF="$PWD/data/certbot/conf"
mkdir -p "$CONF" "$PWD/data/certbot/www"

if [ -f "$CONF/live/$DOMAIN/fullchain.pem" ] && [ -z "${FORCE:-}" ]; then
  echo "Ya existe un certificado para $DOMAIN. Usa FORCE=1 para reemplazarlo."; exit 0
fi

echo "1/5 Creando certificado temporal..."
docker run --rm -v "$CONF:/etc/letsencrypt" --entrypoint sh alpine/openssl -c "
  mkdir -p /etc/letsencrypt/live/$DOMAIN &&
  openssl req -x509 -nodes -newkey rsa:2048 -days 1 \
    -keyout /etc/letsencrypt/live/$DOMAIN/privkey.pem \
    -out /etc/letsencrypt/live/$DOMAIN/fullchain.pem -subj /CN=localhost"

echo "2/5 Levantando proxy y MySQL..."
docker compose up -d proxy mysql

echo "3/5 Quitando el certificado temporal..."
docker compose run --rm --entrypoint sh certbot -c "rm -rf /etc/letsencrypt/live/$DOMAIN /etc/letsencrypt/archive/$DOMAIN /etc/letsencrypt/renewal/$DOMAIN.conf"

echo "4/5 Pidiendo el certificado real a Let's Encrypt..."
docker compose run --rm --entrypoint certbot certbot certonly --webroot -w /var/www/certbot \
  -d "$DOMAIN" --email "$CERT_EMAIL" --agree-tos --no-eff-email --non-interactive

echo "5/5 Recargando Nginx y activando la renovación automática..."
docker compose exec proxy nginx -s reload
docker compose up -d certbot
echo "Listo: https://$DOMAIN/"