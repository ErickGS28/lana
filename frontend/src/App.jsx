import { useEffect, useState } from 'react'
import { onSesionExpirada, sesion } from './api'
import AvisoOffline from './components/Offline'
import Login from './components/Login'
import Finanzas from './components/Finanzas'
import Admin from './components/Admin'

/** Decide qué pantalla mostrar según la sesión y el rol. */
export default function App() {
  const [usuario, setUsuario] = useState(sesion.leer())

  const salir = () => { sesion.borrar(); setUsuario(null) }

  // Si el servidor rechaza el token (venció), se regresa al login.
  useEffect(() => { onSesionExpirada(salir) }, [])

  return (
    <>
      <AvisoOffline />
      {!usuario ? (
        <Login onEntrar={setUsuario} />
      ) : usuario.rol === 'SUPERADMIN' ? (
        <Admin usuario={usuario} onSalir={salir} />
      ) : (
        <Finanzas usuario={usuario} onSalir={salir} />
      )}
    </>
  )
}