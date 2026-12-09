import { useCallback, useEffect, useState } from 'react'
import { api } from '../api'

const VACIO = { nombre: '', email: '', password: '', rol: 'USUARIO', activo: true }

/** CRUD de usuarios. Al editar, dejar la contraseña vacía la conserva. */
export default function AdminUsuarios({ usuarioActual }) {
  const [lista, setLista] = useState([])
  const [form, setForm] = useState(VACIO)
  const [editando, setEditando] = useState(null)
  const [error, setError] = useState('')

  const cargar = useCallback(async () => {
    try { setLista(await api.usuarios()); setError('') } catch (e) { setError(e.message) }
  }, [])
  useEffect(() => { cargar() }, [cargar])

  const cambiar = (e) => {
    const { name, type, checked, value } = e.target
    setForm({ ...form, [name]: type === 'checkbox' ? checked : value })
  }

  const guardar = async (e) => {
    e.preventDefault()
    try {
      if (editando) await api.editarUsuario(editando, form)
      else await api.crearUsuario(form)
      setForm(VACIO)
      setEditando(null)
      await cargar()
    } catch (err) { setError(err.message) }
  }

  const editar = (u) => {
    setEditando(u.id)
    setForm({ nombre: u.nombre, email: u.email, password: '', rol: u.rol, activo: u.activo })
    setError('')
  }
  const cancelar = () => { setEditando(null); setForm(VACIO) }

  const borrar = async (u) => {
    if (!window.confirm(`¿Eliminar a "${u.nombre}"?`)) return
    try { await api.eliminarUsuario(u.id); await cargar() } catch (err) { setError(err.message) }
  }

  return (
    <div className="columnas">
      <section className="panel" aria-labelledby="t-lista-usr">
        <h2 id="t-lista-usr">Usuarios ({lista.length})</h2>
        {error && <div className="error" role="alert">{error}</div>}
        <ul className="tabla">
          {lista.map((u) => (
            <li key={u.id} className="fila-admin">
              <span className="fila-admin-texto">
                <strong>{u.nombre}{!u.activo && <em className="etiqueta inactivo">Inactivo</em>}</strong>
                <small>{u.email} · {u.rol === 'SUPERADMIN' ? 'SuperAdmin' : 'Usuario'}</small>
              </span>
              <button type="button" className="btn-texto" onClick={() => editar(u)}>Editar</button>
              <button type="button" className="btn-texto peligro" onClick={() => borrar(u)}
                disabled={u.id === usuarioActual.id} title={u.id === usuarioActual.id ? 'No puedes eliminarte' : ''}>
                Eliminar
              </button>
            </li>
          ))}
        </ul>
      </section>

      <section className="panel" aria-labelledby="t-form-usr">
        <h2 id="t-form-usr">{editando ? 'Editar usuario' : 'Nuevo usuario'}</h2>
        <form className="formulario" onSubmit={guardar}>
          <div className="campo">
            <label htmlFor="u-nombre">Nombre</label>
            <input id="u-nombre" name="nombre" value={form.nombre} onChange={cambiar} required maxLength={80} />
          </div>
          <div className="campo">
            <label htmlFor="u-email">Correo</label>
            <input id="u-email" name="email" type="email" value={form.email} onChange={cambiar} required />
          </div>
          <div className="campo">
            <label htmlFor="u-pass">Contraseña</label>
            <input id="u-pass" name="password" type="password" value={form.password} onChange={cambiar}
              required={!editando} minLength={8} autoComplete="new-password"
              placeholder={editando ? 'Vacía = no cambiar' : 'Mínimo 8 caracteres'} />
          </div>
          <div className="fila-2">
            <div className="campo">
              <label htmlFor="u-rol">Rol</label>
              <select id="u-rol" name="rol" value={form.rol} onChange={cambiar}>
                <option value="USUARIO">Usuario</option>
                <option value="SUPERADMIN">SuperAdmin</option>
              </select>
            </div>
            <label className="check">
              <input name="activo" type="checkbox" checked={form.activo} onChange={cambiar} />
              Activo
            </label>
          </div>
          <button type="submit" className="btn-primario">{editando ? 'Guardar cambios' : 'Crear usuario'}</button>
          {editando && <button type="button" className="btn-texto centrado" onClick={cancelar}>Cancelar</button>}
        </form>
      </section>
    </div>
  )
}