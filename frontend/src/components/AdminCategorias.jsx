import { useCallback, useEffect, useState } from 'react'
import { api } from '../api'

const VACIA = { nombre: '', tipo: 'GASTO', color: '#F2B705' }

/** CRUD del catálogo de categorías. Una categoría con movimientos no se puede borrar (lo valida el servidor). */
export default function AdminCategorias() {
  const [lista, setLista] = useState([])
  const [form, setForm] = useState(VACIA)
  const [editando, setEditando] = useState(null) // id de la categoría que se edita
  const [error, setError] = useState('')

  const cargar = useCallback(async () => {
    try { setLista(await api.categorias()); setError('') } catch (e) { setError(e.message) }
  }, [])
  useEffect(() => { cargar() }, [cargar])

  const cambiar = (e) => setForm({ ...form, [e.target.name]: e.target.value })

  const guardar = async (e) => {
    e.preventDefault()
    try {
      if (editando) await api.editarCategoria(editando, form)
      else await api.crearCategoria(form)
      setForm(VACIA)
      setEditando(null)
      await cargar()
    } catch (err) { setError(err.message) }
  }

  const editar = (c) => { setEditando(c.id); setForm({ nombre: c.nombre, tipo: c.tipo, color: c.color }); setError('') }
  const cancelar = () => { setEditando(null); setForm(VACIA) }

  const borrar = async (c) => {
    if (!window.confirm(`¿Eliminar la categoría "${c.nombre}"?`)) return
    try { await api.eliminarCategoria(c.id); await cargar() } catch (err) { setError(err.message) }
  }

  return (
    <div className="columnas">
      <section className="panel" aria-labelledby="t-lista-cat">
        <h2 id="t-lista-cat">Categorías ({lista.length})</h2>
        {error && <div className="error" role="alert">{error}</div>}
        <ul className="tabla">
          {lista.map((c) => (
            <li key={c.id} className="fila-admin">
              <span className="punto" style={{ background: c.color }} />
              <span className="fila-admin-texto">
                <strong>{c.nombre}</strong>
                <small>{c.tipo === 'GASTO' ? 'Gasto' : 'Ingreso'}</small>
              </span>
              <button type="button" className="btn-texto" onClick={() => editar(c)}>Editar</button>
              <button type="button" className="btn-texto peligro" onClick={() => borrar(c)}>Eliminar</button>
            </li>
          ))}
        </ul>
      </section>

      <section className="panel" aria-labelledby="t-form-cat">
        <h2 id="t-form-cat">{editando ? 'Editar categoría' : 'Nueva categoría'}</h2>
        <form className="formulario" onSubmit={guardar}>
          <div className="campo">
            <label htmlFor="cat-nombre">Nombre</label>
            <input id="cat-nombre" name="nombre" value={form.nombre} onChange={cambiar} required maxLength={40} />
          </div>
          <div className="fila-2">
            <div className="campo">
              <label htmlFor="cat-tipo">Tipo</label>
              <select id="cat-tipo" name="tipo" value={form.tipo} onChange={cambiar} disabled={!!editando}>
                <option value="GASTO">Gasto</option>
                <option value="INGRESO">Ingreso</option>
              </select>
            </div>
            <div className="campo">
              <label htmlFor="cat-color">Color</label>
              <input id="cat-color" name="color" type="color" value={form.color} onChange={cambiar} />
            </div>
          </div>
          <button type="submit" className="btn-primario">{editando ? 'Guardar cambios' : 'Agregar categoría'}</button>
          {editando && <button type="button" className="btn-texto centrado" onClick={cancelar}>Cancelar</button>}
        </form>
      </section>
    </div>
  )
}