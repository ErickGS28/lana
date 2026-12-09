#!/bin/sh
# Prepara lo que el ambiente necesita ANTES de levantar los contenedores:
#   1. Su red propia (lana-<ambiente>-net) y conecta a ella el proxy y MySQL.
#   2. Su base de datos y su usuario en el MySQL compartido, con permisos solo sobre esa base.
# Es idempotente: se puede ejecutar en cada despliegue.
# Variables: STAGE, DB_NAME, DB_USER, DB_PASSWORD (del .env del ambiente) y MYSQL_ROOT_PASSWORD (credential de Jenkins).
set -eu

RED="lana-${STAGE}-net"

docker network inspect "$RED" >/dev/null 2>&1 || docker network create "$RED"
for c in edge-proxy shared-mysql; do
  docker network inspect "$RED" --format '{{range .Containers}}{{.Name}} {{end}}' | grep -qw "$c" \
    || docker network connect "$RED" "$c"
done

# Espera a que MySQL acepte conexiones.
i=0
until docker exec -e MYSQL_PWD="$MYSQL_ROOT_PASSWORD" shared-mysql mysqladmin ping -uroot --silent >/dev/null 2>&1; do
  i=$((i + 1)); [ "$i" -gt 30 ] && { echo "MySQL no responde"; exit 1; }
  sleep 2
done

docker exec -i -e MYSQL_PWD="$MYSQL_ROOT_PASSWORD" shared-mysql mysql -uroot <<SQL
CREATE DATABASE IF NOT EXISTS \`${DB_NAME}\` CHARACTER SET utf8mb4;
CREATE USER IF NOT EXISTS '${DB_USER}'@'%' IDENTIFIED BY '${DB_PASSWORD}';
ALTER USER '${DB_USER}'@'%' IDENTIFIED BY '${DB_PASSWORD}';
GRANT ALL PRIVILEGES ON \`${DB_NAME}\`.* TO '${DB_USER}'@'%';
FLUSH PRIVILEGES;
SQL
echo "Red $RED y base ${DB_NAME} listas"