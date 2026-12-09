import { useState } from 'react'
import { api, sesion } from '../api'
import Logo from './Logo'

/** Pantalla de inicio de sesión y de registro (alternan con un enlace). */
export default function Login({ onEntrar }) {
  const [registro, setRegistro] = useState(false)
  const [f, setF] = useState({ nombre: '', email: '', password: '' })
  const [error, setError] = useState('')
  const [enviando, setEnviando] = useState(false)

  const cambiar = (e) => setF({ ...f, [e.target.name]: e.target.value })

  const enviar = async (e) => {
    e.preventDefault()
    setError('')
    setEnviando(true)
    try {
      const datos = registro
        ? await api.registro(f.nombre, f.email, f.password)
        : await api.login(f.email, f.password)
      sesion.guardar(datos)
      onEntrar(datos)
    } catch (err) {
      setError(err.message)
    } finally {
      setEnviando(false)
    }
  }

  return (
    <main className="login">
      <div className="login-marca">
        <Logo size={56} />
        <h1>Lana</h1>
        <p>Sabe a dónde se va tu lana</p>
      </div>

      <form className="panel formulario" onSubmit={enviar}>
        <h2>{registro ? 'Crea tu cuenta' : 'Inicia sesión'}</h2>
        {error && <div className="error" role="alert">{error}</div>}

        {registro && (
          <div className="campo">
            <label htmlFor="nombre">Nombre</label>
            <input id="nombre" name="nombre" value={f.nombre} onChange={cambiar} required maxLength={80} autoComplete="name" />
          </div>
        )}
        <div className="campo">
          <label htmlFor="email">Correo</label>
          <input id="email" name="email" type="email" value={f.email} onChange={cambiar} required autoComplete="email" />
        </div>
        <div className="campo">
          <label htmlFor="password">Contraseña</label>
          <input id="password" name="password" type="password" value={f.password} onChange={cambiar} required
            minLength={registro ? 8 : undefined} autoComplete={registro ? 'new-password' : 'current-password'} />
          {registro && <small className="ayuda">Mínimo 8 caracteres.</small>}
        </div>

        <button type="submit" className="btn-primario" disabled={enviando}>
          {enviando ? 'Un momento…' : registro ? 'Crear cuenta' : 'Entrar'}
        </button>
        <button type="button" className="btn-texto centrado" onClick={() => { setRegistro(!registro); setError('') }}>
          {registro ? 'Ya tengo cuenta' : 'No tengo cuenta, quiero registrarme'}
        </button>
      </form>
    </main>
  )
}