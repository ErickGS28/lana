import { useEffect, useState } from 'react'

/** true mientras el navegador tenga conexión. Se actualiza con los eventos online/offline. */
export function useOnline() {
  const [online, setOnline] = useState(navigator.onLine)
  useEffect(() => {
    const subir = () => setOnline(true)
    const bajar = () => setOnline(false)
    window.addEventListener('online', subir)
    window.addEventListener('offline', bajar)
    return () => {
      window.removeEventListener('online', subir)
      window.removeEventListener('offline', bajar)
    }
  }, [])
  return online
}

/** Franja fija que avisa al usuario que está fuera de línea. */
export default function AvisoOffline() {
  const online = useOnline()
  if (online) return null
  return (
    <div className="aviso-offline" role="status">
      Sin conexión. Puedes ver la app, pero no guardar cambios hasta volver a estar en línea.
    </div>
  )
}