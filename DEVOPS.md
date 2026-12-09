# DevOps de Lana: despliegue en la EC2

## Arquitectura

```
Internet ──► DuckDNS (un solo dominio) ──► IP de la EC2

EC2 (Security Group: 22, 8080, 80, 443, 3306)
 ├─ Jenkins (host, :8080) ◄── webhooks de GitHub (jobs lana-test y lana-prod)
 └─ Docker
     ├─ edge-proxy (Nginx :80/:443) ── /lana/          → lana-prod-front   ┐ red lana-prod-net
     │     ▲                         ── /lana-api/      → lana-prod-back    ┘
     │     │ fullchain.pem           ── /lana-test/     → lana-test-front   ┐ red lana-test-net
     │  edge-certbot (renueva)       ── /lana-test-api/ → lana-test-back    ┘
     └─ shared-mysql (:3306)  ← un solo contenedor MySQL para todos los proyectos
            bases y usuarios separados: lana / lana_prod_user  y  lana_test / lana_test_user
```

**Redes aisladas (arquitectura 2 de la clase).** Cada ambiente tiene su propia red. Solo `edge-proxy` y `shared-mysql` se conectan a todas. Un backend ve a MySQL y al proxy, pero no a los backends de otros proyectos ni a los del otro ambiente. Lo hace `scripts/preparar-red-y-bd.sh` en cada despliegue.

**Test y prod aislados:** cada uno tiene su frontend, backend, base de datos, usuario de MySQL y archivo de variables propios.

| Carpeta o archivo | Qué es |
|---|---|
| `backend/`, `frontend/` | El proyecto, con su Dockerfile cada uno. |
| `docker-compose.yml`, `Jenkinsfile`, `scripts/`, `.env.*.example` | IaC de Lana (monorepo: todo en el mismo repositorio). |
| `infra/` | Parte compartida de la EC2 (proxy, certbot, MySQL). Se levanta una vez. |

Cuando se sumen los otros proyectos del equipo (cada uno en **su propio repositorio**, también monorepo front + back + IaC), cada uno agrega su `location` en el proxy (un archivo `infra/proxy/apps/<proyecto>.conf`), usa el mismo `shared-mysql` con su propia base y usuario, y tiene su propia red.

## 1. Requisitos en la EC2
Verifica con: `docker --version`, `docker compose version`, `git --version`, `systemctl status jenkins`.
El usuario `jenkins` debe poder usar Docker: `sudo usermod -aG docker jenkins && sudo systemctl restart jenkins`.

**Security Group (reglas de entrada):**
| Puerto | Motivo |
|---|---|
| 22 | SSH (solo tu IP) |
| 8080 | Jenkins. Si se cierra, los webhooks de GitHub no llegan y no hay despliegues. |
| 80 | HTTP. Certbot lo usa para validar (HTTP-01); si se cierra, los certificados no se renuevan y el HTTPS se cae al caducar. |
| 443 | HTTPS de todas las apps |
| 3306 | MySQL |

## 2. Infraestructura compartida (una sola vez)
```bash
git clone https://github.com/TU_USUARIO/lana.git && cd lana/infra
cp .env.example .env && nano .env        # DOMAIN, CERT_EMAIL, MYSQL_ROOT_PASSWORD, DuckDNS
bash init-cert.sh                        # crea el certificado SSL y levanta proxy + MySQL + certbot
```
Antes, en duckdns.org, el subdominio debe apuntar a la IP de la EC2 (usa IP elástica; si no, programa `duckdns-update.sh` en cron).

Comprueba: `https://TU_DOMINIO/` redirige a `/lana/` (dará 502 hasta que se despliegue la app).

> Si recreas `edge-proxy` o `shared-mysql` (por ejemplo `docker compose up -d --force-recreate`), pierden la conexión a las redes de los proyectos. Se restablece sola en el siguiente despliegue, o con `docker network connect lana-prod-net edge-proxy` (y igual para `shared-mysql` y `lana-test-net`).

## 3. Jenkins
Plugins: Pipeline, Git, GitHub, Credentials Binding.

**Credentials** (Manage Jenkins → Credentials):
| ID | Tipo | Contenido |
|---|---|---|
| `github-lana` | Username with password (token) | Acceso al repositorio |
| `lana-env-test` | Secret file | `.env.test.example` con valores reales |
| `lana-env-prod` | Secret file | `.env.prod.example` con valores reales |
| `mysql-root-password` | Secret text | El mismo `MYSQL_ROOT_PASSWORD` de `infra/.env` |

En los archivos de entorno, test y prod deben tener `DB_NAME`, `DB_USER`, `DB_PASSWORD`, `JWT_SECRET` y `ADMIN_PASSWORD` **distintos**. Evita espacios, comillas y `$` en los valores. El pipeline crea la base y el usuario de cada ambiente con la clave root.

**Dos pipelines por proyecto** (New Item → Pipeline, con el nombre exacto):

| Job | Branch Specifier | Despliega |
|---|---|---|
| `lana-test` | `*/test` | `https://DOMINIO/lana-test/` |
| `lana-prod` | `*/prod` | `https://DOMINIO/lana/` |

En ambos: Definition = *Pipeline script from SCM* → Git → URL del repo → credential `github-lana` → Script Path `Jenkinsfile`, y marcar *GitHub hook trigger for GITScm polling*. El `Jenkinsfile` es el mismo; el ambiente sale del nombre del job.

**Webhook** (GitHub → Settings → Webhooks): `http://IP_EC2:8080/github-webhook/`, `application/json`, evento `push`. Un push a `test` dispara `lana-test`; uno a `prod` dispara `lana-prod`.

Etapas del pipeline: pruebas unitarias del backend → lint del frontend → preparar red y base de datos → construir y desplegar → pruebas de integración (`scripts/prueba-integracion.sh`: health, 401 sin token, login, catálogo desde la BD y permisos por rol, sobre los contenedores ya desplegados).

## 4. Flujo de ramas
`main` solo recibe la subida inicial y no se vuelve a tocar. Todo el trabajo va por `develop` → PR → `test` → PR → `prod`.

| Rama | Rol |
|---|---|
| `main` | Subida inicial. No se toca. |
| `develop` | Desarrollo y pruebas unitarias (`cd backend && ./mvnw test`, `cd frontend && npm run lint`). Se trabaja con ramas `feature/*` que se integran aquí. |
| `test` | Solo recibe PR desde `develop`. Despliega el ambiente de pruebas y corre las pruebas de integración. |
| `prod` | Solo recibe PR desde `test`. Es el release. |

```bash
git init -b main
git add . && git commit -m "Subida inicial de Lana"
git remote add origin https://github.com/TU_USUARIO/lana.git && git push -u origin main
git switch -c develop && git push -u origin develop
git switch -c test && git push -u origin test
git switch -c prod && git push -u origin prod
git switch develop
```
Recomendado: en GitHub, protege `test` y `prod` (Settings → Branches → require a pull request) para que solo se pueda entrar por PR. Usa mensajes de commit claros, por ejemplo `feat: CRUD de categorías` o `fix: validar monto negativo`.

## 5. PWA y modo sin conexión
- **Instalable:** `manifest.webmanifest` con iconos (incluido maskable) y service worker. Requiere HTTPS, que da el proxy.
- **Sin conexión:** la interfaz abre desde caché; las consultas (GET) ya cargadas se pueden volver a ver; una franja avisa "Sin conexión".
- **Cambios sin red (POST, PUT, DELETE):** no se guardan en caché. El service worker responde 503 con el mensaje "el cambio no se guardó" y el botón de agregar se deshabilita.
- **Privacidad:** la caché de datos se borra al iniciar y al cerrar sesión, para que otra persona en el mismo dispositivo no vea datos ajenos. Login y registro nunca se guardan.
- **Cómo sabe el service worker cuál es la API:** la página lo registra con el parámetro `?api=` (la URL absoluta de `VITE_API_URL`), así que funciona con cualquier ruta, en local o detrás del proxy.

## 6. Verificación
- `docker ps`: solo `edge-proxy` publica 80/443 y `shared-mysql` el 3306. Los contenedores `lana-*` no muestran puertos.
- `https://DOMINIO/lana/`: carga con candado. Inicia sesión con el SuperAdmin de `lana-env-prod`.
- DevTools → Application: manifest, service worker e instalación. En Network, marca *Offline* y recarga: la app abre y muestra lo ya cargado.
- Aislamiento: desde `lana-test-back` no se alcanza `lana-prod-back` (`docker exec lana-test-back getent hosts lana-prod-back` no devuelve nada).
- Renovación del certificado: `docker compose -f infra/docker-compose.yml run --rm --entrypoint certbot certbot renew --dry-run`.

## 7. Problemas comunes
| Síntoma | Causa |
|---|---|
| 502 en `/lana/` | `lana-prod-front` no está arriba: revisa el job o `docker ps -a`. |
| `Access denied for user` en el backend | `DB_USER` o `DB_PASSWORD` del `.env` cambiaron; el pipeline los vuelve a aplicar en el siguiente despliegue. |
| `No such container: shared-mysql` | Falta levantar `infra/` antes de desplegar. |
| Permission denied de Docker en el job | `jenkins` no está en el grupo `docker`. |
| certbot falla al emitir | El dominio no apunta a la EC2 o el puerto 80 está cerrado. |
| El job dice "solo despliega test y prod" | El job no se llama `lana-test` o `lana-prod`. |

## Sin verificar todavía
Este montaje no se ha probado en una EC2 real: Docker estaba apagado en el equipo de desarrollo, así que solo se validó la sintaxis de los `docker-compose.yml` y el build del frontend con las rutas de producción. Los scripts de shell (`scripts/`, `infra/*.sh`) tampoco se han ejecutado. El comportamiento offline de la PWA sí se probó en Edge con el build de producción (ver el changelog), pero no detrás de HTTPS ni en un celular.
