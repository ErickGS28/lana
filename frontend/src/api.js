// Cliente de la API. VITE_API_URL es la ruta completa de la API:
//  - desarrollo: http://localhost:8080/api
//  - detrás del proxy inverso: /lana-api (mismo dominio, el proxy lo reenvía al backend)
const API = import.meta.env.VITE_API_URL ?? 'http://localhost:8080/api'
// URL absoluta de la API (con / al final). Se le pasa al service worker para que sepa qué peticiones son de datos.
export const API_ABSOLUTA = new URL(API, window.location.href).href.replace(/\/?$/, '/')
// Test y prod comparten dominio: la sesión y la caché de datos llevan la ruta base (/lana/ o /lana-test/).
const AMBITO = import.meta.env.BASE_URL
const CLAVE = `lana.sesion:${AMBITO}`

// ---- Sesión (se guarda en localStorage para sobrevivir a recargas) ----
// El service worker guarda en la caché "lana-datos:<ruta>" las respuestas de la API para poder consultarlas sin conexión.
// Esa caché se vacía al entrar y al salir, para que nadie vea datos de la sesión anterior.
const limpiarDatosOffline = () => { if ('caches' in window) caches.delete(`lana-datos:${AMBITO}`) }

export const sesion = {
  leer() {
    try { return JSON.parse(localStorage.getItem(CLAVE)) } catch { return null }
  },
  guardar(datos) { limpiarDatosOffline(); localStorage.setItem(CLAVE, JSON.stringify(datos)) },
  borrar() { limpiarDatosOffline(); localStorage.removeItem(CLAVE) },
}

/** Se ejecuta cuando el servidor dice que el token ya no sirve (App lo usa para volver al login). */
let alExpirar = () => {}
export const onSesionExpirada = (fn) => { alExpirar = fn }

async function req(path, options = {}) {
  const token = sesion.leer()?.token
  let res
  try {
    res = await fetch(`${API}${path}`, {
      ...options,
      headers: {
        'Content-Type': 'application/json',
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
      },
    })
  } catch {
    throw new Error(navigator.onLine ? 'No se pudo conectar con el servidor.' : 'Sin conexión a internet.')
  }
  if (res.status === 204) return null
  const data = await res.json().catch(() => ({}))
  // 401 en una ruta protegida = token vencido o inválido. En el login es simplemente clave incorrecta.
  if (res.status === 401 && token) alExpirar()
  if (!res.ok) throw new Error(data.error ?? `Error ${res.status}`)
  return data
}

const cuerpo = (obj) => JSON.stringify(obj)

export const api = {
  // Autenticación
  login: (email, password) => req('/auth/login', { method: 'POST', body: cuerpo({ email, password }) }),
  registro: (nombre, email, password) =>
    req('/auth/registro', { method: 'POST', body: cuerpo({ nombre, email, password }) }),

  // Finanzas del usuario
  resumen: (mes) => req(`/resumen?mes=${mes}`),
  movimientos: (mes, categoriaId) =>
    req(`/movimientos?mes=${mes}${categoriaId ? `&categoria=${categoriaId}` : ''}`),
  crear: (m) => req('/movimientos', { method: 'POST', body: cuerpo(m) }),
  eliminar: (id) => req(`/movimientos/${id}`, { method: 'DELETE' }),
  fijarPresupuesto: (categoriaId, limite) =>
    req(`/presupuestos/${categoriaId}`, { method: 'PUT', body: cuerpo({ limite }) }),
  quitarPresupuesto: (categoriaId) => req(`/presupuestos/${categoriaId}`, { method: 'DELETE' }),

  // Catálogo de categorías (leer: todos; modificar: SuperAdmin)
  categorias: () => req('/categorias'),
  crearCategoria: (c) => req('/categorias', { method: 'POST', body: cuerpo(c) }),
  editarCategoria: (id, c) => req(`/categorias/${id}`, { method: 'PUT', body: cuerpo(c) }),
  eliminarCategoria: (id) => req(`/categorias/${id}`, { method: 'DELETE' }),

  // Usuarios (SuperAdmin)
  usuarios: () => req('/admin/usuarios'),
  crearUsuario: (u) => req('/admin/usuarios', { method: 'POST', body: cuerpo(u) }),
  editarUsuario: (id, u) => req(`/admin/usuarios/${id}`, { method: 'PUT', body: cuerpo(u) }),
  eliminarUsuario: (id) => req(`/admin/usuarios/${id}`, { method: 'DELETE' }),
}