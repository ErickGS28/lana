import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import './index.css'
import App from './App.jsx'
import { API_ABSOLUTA } from './api'

createRoot(document.getElementById('root')).render(
  <StrictMode>
    <App />
  </StrictMode>,
)

// PWA: registra el service worker (solo en producción) para poder instalar la app y abrirla sin conexión.
// Se le pasa la URL de la API en el parámetro "api" para que sepa qué peticiones son de datos.
if ('serviceWorker' in navigator && import.meta.env.PROD) {
  window.addEventListener('load', () => {
    const sw = `${import.meta.env.BASE_URL}sw.js?api=${encodeURIComponent(API_ABSOLUTA)}`
    navigator.serviceWorker.register(sw)
  })
}