import { useState } from 'react'
import { hoy } from '../utils'
import { useOnline } from './Offline'

const inicial = (tipo) => ({ concepto: '', monto: '', tipo, categoriaId: '', fecha: hoy() })

/** categorias: catálogo completo (con tipo); aquí se filtran las del tipo elegido. */
export default function Formulario({ categorias, onCrear }) {
  const [f, setF] = useState(inicial('GASTO'))
  const [enviando, setEnviando] = useState(false)
  const online = useOnline()

  const cambiar = (e) => setF({ ...f, [e.target.name]: e.target.value })
  const delTipo = categorias.filter((c) => c.tipo === f.tipo)
  const categoriaId = delTipo.some((c) => String(c.id) === String(f.categoriaId)) ? f.categoriaId : (delTipo[0]?.id ?? '')
  const cambiarTipo = (tipo) => setF({ ...f, tipo, categoriaId: '' })

  const enviar = async (e) => {
    e.preventDefault()
    setEnviando(true)
    const ok = await onCrear({ ...f, categoriaId: Number(categoriaId), monto: Number(f.monto) })
    setEnviando(false)
    if (ok) setF({ ...inicial(f.tipo), fecha: f.fecha })
  }

  return (
    <form className="formulario" onSubmit={enviar}>
      <div className="segmentos" role="group" aria-label="Tipo de movimiento">
        <button type="button" className={f.tipo === 'GASTO' ? 'activo' : ''} aria-pressed={f.tipo === 'GASTO'} onClick={() => cambiarTipo('GASTO')}>
          Gasto
        </button>
        <button type="button" className={f.tipo === 'INGRESO' ? 'activo' : ''} aria-pressed={f.tipo === 'INGRESO'} onClick={() => cambiarTipo('INGRESO')}>
          Ingreso
        </button>
      </div>

      <div className="campo">
        <label htmlFor="monto">Monto</label>
        <input id="monto" name="monto" type="number" inputMode="decimal" min="0.01" step="0.01" placeholder="0.00"
          value={f.monto} onChange={cambiar} required />
      </div>
      <div className="campo">
        <label htmlFor="concepto">¿En qué fue?</label>
        <input id="concepto" name="concepto" placeholder="Ej. Tacos, renta, quincena" value={f.concepto}
          onChange={cambiar} required maxLength={100} />
      </div>
      <div className="fila-2">
        <div className="campo">
          <label htmlFor="categoria">Categoría</label>
          <select id="categoria" name="categoriaId" value={categoriaId} onChange={cambiar} required>
            {delTipo.map((c) => <option key={c.id} value={c.id}>{c.nombre}</option>)}
          </select>
        </div>
        <div className="campo">
          <label htmlFor="fecha">Fecha</label>
          <input id="fecha" name="fecha" type="date" value={f.fecha} onChange={cambiar} required />
        </div>
      </div>
      <button type="submit" className="btn-primario" disabled={enviando || !online}>
        {!online ? 'Sin conexión' : enviando ? 'Guardando…' : `Agregar ${f.tipo === 'GASTO' ? 'gasto' : 'ingreso'}`}
      </button>
    </form>
  )
}
