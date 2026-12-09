#!/bin/sh
# Prueba de integración del ambiente ya desplegado: backend + base de datos + seguridad, todo junto.
# Corre dentro de la red del ambiente (el backend no publica puertos).
# Variables: STAGE, ADMIN_EMAIL, ADMIN_PASSWORD.
set -eu

API="http://lana-${STAGE}-back:8080"
fallo() { echo "FALLÓ: $1"; exit 1; }

# 1. El backend arranca y se conecta a MySQL (hasta 2.5 min).
i=0
until curl -fsS "$API/actuator/health" | grep -q '"UP"'; do
  i=$((i + 1)); [ "$i" -gt 30 ] && fallo "el backend no quedó arriba"
  sleep 5
done
echo "OK health"

# 2. Sin token, la API protegida responde 401.
codigo=$(curl -s -o /dev/null -w '%{http_code}' "$API/api/categorias")
[ "$codigo" = "401" ] || fallo "sin token debía dar 401 y dio $codigo"
echo "OK 401 sin token"

# 3. Login del SuperAdmin con las credenciales del ambiente.
respuesta=$(curl -fsS -X POST "$API/api/auth/login" -H 'Content-Type: application/json' \
  -d "{\"email\":\"$ADMIN_EMAIL\",\"password\":\"$ADMIN_PASSWORD\"}") || fallo "login del SuperAdmin"
token=$(echo "$respuesta" | sed -n 's/.*"token":"\([^"]*\)".*/\1/p')
[ -n "$token" ] || fallo "el login no devolvió token"
echo "OK login"

# 4. Con token, el catálogo viene de la base de datos.
curl -fsS "$API/api/categorias" -H "Authorization: Bearer $token" | grep -q '"nombre"' || fallo "catálogo de categorías vacío"
echo "OK categorías"

# 5. El SuperAdmin no tiene acceso a las finanzas personales (regla de roles).
codigo=$(curl -s -o /dev/null -w '%{http_code}' "$API/api/resumen" -H "Authorization: Bearer $token")
[ "$codigo" = "403" ] || fallo "SuperAdmin en /api/resumen debía dar 403 y dio $codigo"
echo "OK permisos por rol"
echo "Pruebas de integración correctas en $STAGE"