# Estado actual del proyecto

Última actualización: 2026-12-03

## Resumen
**Lana** es un gestor de finanzas personales (ingresos, gastos y presupuestos por categoría) con login, dos roles y PWA. Proyecto integrador de Gestión del Proceso de Desarrollo de Software. El código está completo y probado en local. La parte DevOps está escrita pero **no se ha probado en Docker ni en la EC2**.

## Stack
| Capa | Tecnología |
|---|---|
| Backend | Spring Boot 4, Java 21, Spring Data JPA, Spring Security, JWT (jjwt 0.12), Bean Validation, Actuator |
| Base de datos | MySQL 8.4 (H2 en modo MySQL para los tests) |
| Frontend | React 19 + Vite, CSS propio, PWA (manifest + service worker propio) |
| Contenedores | Docker, Docker Compose, Nginx |
| CI/CD | Jenkins (en el host de la EC2), webhooks de GitHub |

## Estructura
```
lana/
  backend/        API REST + Dockerfile (etapas: deps, test, build, runtime)
  frontend/       SPA + PWA + Dockerfile (etapas: deps, test, build, nginx) + nginx.conf
  infra/          Parte compartida de la EC2: proxy Nginx, certbot, MySQL, scripts de certificado y DuckDNS
  scripts/        preparar-red-y-bd.sh, prueba-integracion.sh (los usa el Jenkinsfile)
  docker-compose.yml   backend + frontend de un ambiente (test o prod)
  Jenkinsfile          pipeline de los jobs lana-test y lana-prod
  .env.test.example / .env.prod.example   plantillas de variables por ambiente
  DEVOPS.md            guía de despliegue paso a paso
  changelog/           este documento
```

## Cumplimiento de los criterios del profesor

### Generales
| Requisito | Estado |
|---|---|
| Objetivo alcanzable | Hecho |
| Backend, frontend y base de datos | Hecho |
| Montado en AWS EC2 | **Pendiente** (guía en `DEVOPS.md`) |
| Contexto de seguridad (login, validación, roles, tokens) | Hecho: JWT, BCrypt, validación de entrada, permisos por rol, datos aislados por usuario |
| Módulos por rol | Hecho: panel de administración (SuperAdmin) y finanzas (Usuario) |
| SuperAdmin con CRUD de catálogos | Hecho: categorías y usuarios |
| Mínimo 2 roles | Hecho: `SUPERADMIN` y `USUARIO` |
| UI/UX funcional y atractiva | Hecho; falta revisarla en un celular real |

### En materia (DevOps)
| Requisito | Estado |
|---|---|
| EC2 con Jenkins, Docker y git | **Por verificar** en la EC2 |
| Proyecto desplegado con Docker | Escrito, sin probar |
| Pipelines de test y prod | Escrito (`Jenkinsfile`, jobs `lana-test` y `lana-prod`), sin probar |
| Pipelines y webhooks configurados | **Pendiente** de configurar en Jenkins y GitHub |
| IaC (Dockerfile, Jenkinsfile, compose, .env) | Hecho |
| HTTP interno, sin puertos publicados por los contenedores | Hecho en el compose; falta verificar el Security Group |
| Dominio DuckDNS | **Pendiente** (script `infra/duckdns-update.sh` listo) |
| Certbot para renovar SSL | Escrito (`infra/`), sin probar |
| Proxy inverso con HTTPS, una sola configuración | Escrito (`infra/proxy`), sin probar |
| Acceso externo por dominio y HTTPS | **Pendiente** |
| PWA (extra): instalable y modo offline | Hecho y probado en Edge |

### No funcionales
| Criterio | Estado |
|---|---|
| Todo bajo HTTPS | Depende del despliegue |
| Proyecto no reciclado | El proyecto empezó como "gestor de incidencias" y se rehízo como Lana; el historial de git debería reflejarlo |
| Historial creíble de desarrollo | **Pendiente**: aún no es un repositorio git |
| Flujo `main -> develop -> test -> prod` | **Pendiente**: comandos en `DEVOPS.md` |
| Variables y credenciales de GitHub como credentials de Jenkins | Diseñado (`lana-env-test`, `lana-env-prod`, `mysql-root-password`, `github-lana`), sin configurar |

### Puntos de la clase (aclaraciones)
- Un solo contenedor MySQL para todos los proyectos, una base de datos por ambiente. Hecho.
- Redes aisladas por proyecto y ambiente (arquitectura 2). Hecho en los scripts y el compose; sin probar.
- Un solo dominio y una sola configuración de proxy con un `location` por app. Hecho.
- Test y prod con su propio frontend, backend, base de datos, usuario de MySQL y credenciales. Hecho en el diseño; sin probar.
- Cada proyecto en su propio repositorio con frontend, backend e IaC juntos. Lana cumple. `infra/` está dentro de este repo por ahora.
- Pruebas unitarias en `develop` y de integración en `test`. El pipeline corre las unitarias y luego las de integración sobre el ambiente desplegado.

## Funcionalidad
**Usuario:** registro e inicio de sesión; movimientos (ingreso o gasto) con categoría y fecha; navegación por mes; tarjetas de ingresos, gastos y balance; dona y lista por categoría; presupuesto mensual por categoría con estados (en control, cerca del límite, excedido); resumen en lenguaje natural.

**SuperAdmin:** CRUD de categorías (no se borran si tienen movimientos o presupuestos) y CRUD de usuarios (no puede eliminarse, desactivarse ni quitarse el rol a sí mismo; un usuario con movimientos solo se desactiva).

**PWA:** instalable; la interfaz abre sin conexión; las consultas ya cargadas se pueden volver a ver; sin red los cambios (POST, PUT, DELETE) se rechazan con "el cambio no se guardó" y el botón de agregar se deshabilita; franja naranja "Sin conexión"; la caché de datos se borra al iniciar y cerrar sesión.

## Seguridad
- Contraseñas con BCrypt; token JWT firmado (`JWT_SECRET`, vigencia `JWT_HORAS`, 8 por defecto).
- 401 sin token o con token inválido, 403 con rol sin permiso; mismo mensaje para correo o clave incorrectos.
- Validación de entrada con Bean Validation; consultas filtradas por el usuario del token.
- CORS limitado a `CORS_ORIGINS`. Detrás del proxy la app y la API comparten dominio.
- Actuator solo expone `health`, y el proxy no publica `/actuator`.

## Verificación realizada
- Backend: 24 pruebas pasan (17 unitarias de servicios, 6 de integración de seguridad con MockMvc/H2, 1 de contexto).
- Backend contra MySQL local (base `lana_dev`): arranca, crea las tablas, login y consultas correctos.
- Frontend: `npm run build` correcto; `npm run lint` con 0 errores y 5 warnings de React (cargar datos dentro de un efecto).
- PWA en Edge con el build de producción: 18 de 18 comprobaciones (service worker activo, instalable, caché de consultas, aviso sin conexión, 503 en POST/DELETE sin servidor, app abierta con backend y servidor web apagados, caché borrada al salir). Se halló y corrigió un error: el JS y CSS no se guardaban en caché.
- Sintaxis de los dos `docker-compose.yml` validada con `docker compose config`.
- Build del frontend con las rutas de producción (`/lana/`, `/lana-api`) correcto.

## No probado
- Build de las imágenes Docker y arranque del compose (Docker Desktop estaba apagado).
- Scripts de shell: `scripts/*.sh` e `infra/*.sh`.
- Configuración de Nginx, certbot, DuckDNS y Jenkins.
- Instalación de la PWA en un celular y la PWA detrás de HTTPS.
- Pantallas de login y administración revisadas a ojo en el navegador (solo se probó el flujo del usuario demo).

## Cómo correrlo en local
```
# Backend (usa la base lana_dev para no chocar con la antigua "lana")
cd backend
$env:DB_URL='jdbc:mysql://localhost:3306/lana_dev?createDatabaseIfNotExist=true&serverTimezone=UTC'
$env:SEED_DEMO='true'
.\mvnw.cmd spring-boot:run

# Frontend
cd frontend
npm install
npm run dev        # http://localhost:5173
```
| Rol | Correo | Contraseña |
|---|---|---|
| SuperAdmin | `admin@lana.com` | `Admin12345` |
| Usuario con datos de ejemplo | `demo@lana.com` | `Demo12345` |

Para probar la PWA hay que compilar (`npm run build`) y servir el resultado (`npm run preview`), porque el service worker solo se registra en producción.

## Riesgos y detalles para revisar
- **Valores por defecto de desarrollo** (`JWT_SECRET`, `admin@lana.com` / `Admin12345`): no deben llegar a producción; en la EC2 salen de las credentials de Jenkins.
- **Esquema de base de datos:** usa `ddl-auto=update`, sin migraciones. Una base creada con la versión anterior (sin usuarios) hay que borrarla.
- **Sin límite de intentos de login** ni bloqueo de cuenta.
- **El token JWT se guarda en `localStorage`**: simple, pero expuesto si hubiera una falla XSS.
- **Los cambios sin conexión no se encolan:** se rechazan con aviso. Una cola con sincronización posterior sería una mejora.
- **No hay pruebas automáticas del frontend.** El pipeline solo hace lint.
- **Dependencia innecesaria:** `spring-boot-h2console` sigue en el `pom.xml`; la ruta está bloqueada por seguridad, pero conviene quitarla.
- **Aviso de arranque:** Spring imprime una contraseña generada de `UserDetailsService`; no se usa, es solo ruido.
- **Pipeline:** los valores de los archivos `.env.*` no deben llevar espacios, comillas ni `$`, porque el pipeline los usa en shell y en SQL.
- **Si se recrean `edge-proxy` o `shared-mysql`**, pierden la conexión a las redes de los proyectos hasta el siguiente despliegue.

## Pendiente (en orden)
1. Probar el build de las imágenes y el compose en local con Docker Desktop encendido, incluidos los scripts.
2. Crear el repositorio git: `main` (subida inicial) → `develop` → `test` → `prod`, con commits pequeños y claros. Comandos en `DEVOPS.md`.
3. En la EC2: Security Group (22, 8080, 80, 443, 3306), DuckDNS, `infra/` con `init-cert.sh`, credentials y dos jobs en Jenkins, webhook de GitHub.
4. Primer despliegue en `test` y luego en `prod` por pull request. Verificar HTTPS, aislamiento de redes y la PWA en un celular.
5. Decidir dónde vive `infra/` cuando se sumen los otros proyectos del equipo.

## Historial
- 2026-12-03 (4): PWA verificada en navegador real. El service worker recibe la URL de la API por parámetro y se corrigió el guardado de archivos estáticos en caché.
- 2026-12-03 (3): Redes aisladas por ambiente, usuario y base de MySQL propios por ambiente, pruebas de integración en el pipeline, caché offline de datos en la PWA.
- 2026-12-03 (2): Infraestructura (proxy, certbot, MySQL compartido), Jenkinsfile y rutas bajo subpath (`/lana/`, `/lana-api/`).
- 2026-12-03: Login con JWT, roles SUPERADMIN y USUARIO, categorías como catálogo en base de datos (CRUD), CRUD de usuarios, datos por usuario, PWA con aviso sin conexión.
- 2026-11-17: Proyecto Lana (finanzas personales) con Docker. Se retiró el Jenkinsfile.
