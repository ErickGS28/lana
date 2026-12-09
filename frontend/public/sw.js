// Service worker de Lana (PWA).
//
// Estrategias:
//  - Interfaz (html, js, css, iconos): primero la copia guardada y se actualiza en segundo plano.
//    Las páginas van primero a la red; sin red se sirve index.html guardado.
//  - API, peticiones GET (resumen, movimientos, categorías...): primero la red; si no hay red se responde con
//    la última respuesta guardada, así se puede consultar lo que ya se había cargado.
//  - API, peticiones que modifican (POST, PUT, DELETE): nunca se guardan. Sin red se responde un error 503 claro
//    para que la interfaz avise que el cambio NO se guardó.
//  - Login y registro (/auth/) nunca se guardan.
//
// La URL de la API llega en el parámetro ?api= con el que la página registra este archivo (ver main.jsx).
const ESTATICOS = 'lana-estaticos-v4'
const DATOS = 'lana-datos' // la página la vacía al entrar y al salir (ver api.js)
const RAIZ = self.registration.scope // ej. https://dominio/lana/
const RAIZ_API = new URL(self.location).searchParams.get('api') // ej. https://dominio/lana-api/
const BASE = ['', 'index.html', 'manifest.webmanifest', 'favicon.svg', 'icon-192.png', 'icon-512.png'].map((p) => RAIZ + p)

self.addEventListener('install', (e) => {
  e.waitUntil(caches.open(ESTATICOS).then((c) => c.addAll(BASE)).then(() => self.skipWaiting()))
})

// Al activarse, borra las cachés de la interfaz de versiones anteriores.
self.addEventListener('activate', (e) => {
  e.waitUntil(
    caches.keys()
      .then((claves) => Promise.all(claves.filter((k) => k !== ESTATICOS && k !== DATOS).map((k) => caches.delete(k))))
      .then(() => self.clients.claim()),
  )
})

const respuestaSinConexion = (mensaje) =>
  new Response(JSON.stringify({ error: mensaje }), {
    status: 503,
    headers: { 'Content-Type': 'application/json; charset=utf-8' },
  })

async function api(request) {
  // Cambios (POST, PUT, DELETE): se intenta enviar; si no hay red, se avisa que no se guardó.
  if (request.method !== 'GET') {
    try {
      return await fetch(request)
    } catch {
      return respuestaSinConexion('Sin conexión: el cambio no se guardó. Inténtalo cuando vuelvas a estar en línea.')
    }
  }
  // Consultas (GET): red primero, y se guarda copia para cuando no haya red.
  try {
    const res = await fetch(request)
    if (res.ok) {
      const copia = res.clone()
      caches.open(DATOS).then((c) => c.put(request.url, copia))
    }
    return res
  } catch {
    const guardada = await caches.match(request.url, { cacheName: DATOS })
    return guardada || respuestaSinConexion('Sin conexión y esa información aún no se había cargado.')
  }
}

self.addEventListener('fetch', (e) => {
  const { request } = e
  const url = request.url

  if (RAIZ_API && url.startsWith(RAIZ_API)) {
    if (url.startsWith(RAIZ_API + 'auth/')) return // login y registro: directo a la red
    e.respondWith(api(request))
    return
  }

  if (request.method !== 'GET' || !url.startsWith(RAIZ)) return

  // Páginas: primero la red (última versión); sin red, la copia guardada.
  if (request.mode === 'navigate') {
    e.respondWith(fetch(request).catch(() => caches.match(RAIZ + 'index.html')))
    return
  }

  // Archivos estáticos: copia guardada primero, y se actualiza en segundo plano.
  e.respondWith(
    caches.match(request).then((guardado) => {
      const red = fetch(request).then((res) => {
        // La copia se hace ya: si se clonara después, el navegador ya habría consumido la respuesta.
        if (res.ok) {
          const copia = res.clone()
          caches.open(ESTATICOS).then((c) => c.put(request, copia))
        }
        return res
      })
      return guardado || red
    }),
  )
})