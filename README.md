# Lana

Gestor de finanzas personales: registra ingresos y gastos, ve a dónde se va tu dinero por categoría y define límites mensuales para no pasarte.

- **backend/**: Spring Boot 4 / Java 21 + MySQL. API en `/api`, seguridad con JWT.
- **frontend/**: React (Vite), PWA instalable con aviso de modo sin conexión. Se sirve con Nginx en Docker.
- **docker-compose.yml**: backend + frontend de un ambiente (test o prod).
- **infra/**: proxy inverso (Nginx), certbot y MySQL compartido de la EC2.
- **Jenkinsfile** y **scripts/**: pipeline de los ambientes test y prod.
- **changelog/**: estado y cambios del proyecto.

## Roles
| Rol | Qué puede hacer |
|---|---|
| `SUPERADMIN` | CRUD del catálogo de categorías y CRUD de usuarios. No usa las finanzas. |
| `USUARIO` | Sus propios movimientos, presupuestos y resumen. Solo ve sus datos. |

El registro público siempre crea usuarios `USUARIO`. El primer SuperAdmin se crea al arrancar con `ADMIN_EMAIL` y `ADMIN_PASSWORD`.

## Seguridad
- Inicio de sesión con correo y contraseña; las contraseñas se guardan con BCrypt.
- Token JWT firmado (`JWT_SECRET`, dura `JWT_HORAS`, 8 por defecto) enviado en `Authorization: Bearer ...`.
- Permisos por rol en `SecurityConfig` (401 sin token, 403 sin permiso).
- Validación de entrada con Bean Validation (correo, longitud de clave, montos, color, etc.).
- Cada consulta filtra por el usuario del token: nadie ve ni borra datos ajenos.
- CORS limitado a `CORS_ORIGINS`.

## Reglas de negocio (cubiertas por tests)
- Un gasto solo puede usar categorías de gasto y un ingreso solo categorías de ingreso.
- Solo las categorías de gasto tienen presupuesto mensual, y el límite debe ser mayor a cero.
- Nivel de presupuesto: OK (< 80% del límite), CERCA (80% a 100%), EXCEDIDO (> 100%).
- Una categoría con movimientos o presupuestos no se puede eliminar; un usuario con movimientos solo se desactiva.
- El SuperAdmin no puede eliminarse, desactivarse ni quitarse el rol a sí mismo.

## Desarrollo local
```
# Base de datos (o usa tu MySQL local con root/root; la base `lana` se crea sola)
docker run -d --name mysql -e MYSQL_DATABASE=lana -e MYSQL_ROOT_PASSWORD=root -p 3306:3306 mysql:8.4

# Backend (puerto 8080). SEED_DEMO=true crea demo@lana.com / Demo12345 con datos de ejemplo.
cd backend
mvnw.cmd spring-boot:run        # Linux/Mac: ./mvnw spring-boot:run

# Frontend (puerto 5173)
cd frontend
npm install
npm run dev
```
Usuario por defecto en desarrollo: `admin@lana.com` / `Admin12345` (SuperAdmin).

> Si ya tenías una base `lana` de la versión anterior (sin usuarios), bórrala: el esquema cambió.

## Despliegue
Docker, proxy inverso con HTTPS, Jenkins y DuckDNS: ver [DEVOPS.md](DEVOPS.md). Los contenedores no publican puertos; solo el proxy de `infra/` recibe tráfico (80/443).
## PWA
`frontend/public/manifest.webmanifest` y `frontend/public/sw.js`. Permite instalar la app y abrir la interfaz sin conexión; los datos nunca se guardan en caché. Las consultas ya cargadas se pueden ver sin conexión y los cambios sin red se rechazan con un aviso claro. Cuando no hay internet aparece una franja naranja. El service worker solo se registra en el build de producción (`npm run build`).

## Endpoints
| Método | Ruta | Quién |
|---|---|---|
| POST | `/api/auth/login`, `/api/auth/registro` | Público |
| GET | `/api/categorias` | Cualquier usuario autenticado |
| POST, PUT, DELETE | `/api/categorias[/{id}]` | SuperAdmin |
| GET, POST, PUT, DELETE | `/api/admin/usuarios[/{id}]` | SuperAdmin |
| GET | `/api/resumen?mes=YYYY-MM` | Usuario |
| GET, POST, DELETE | `/api/movimientos[?mes=&categoria=id]`, `/{id}` | Usuario |
| GET, PUT, DELETE | `/api/presupuestos`, `/{categoriaId}` con `{"limite": 3000}` | Usuario |
| GET | `/actuator/health` | Público |
