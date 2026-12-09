import { useState } from 'react'
import { dinero } from '../utils'

const ETIQUETA_NIVEL = { OK: 'En control', CERCA: 'Cerca del límite', EXCEDIDO: 'Excedido' }

function FilaCategoria({ c, seleccionada, onSeleccion, onFijar, onQuitar }) {
  const [editando, setEditando] = useState(false)
  const [valor, setValor] = useState('')
  const info = c.categoria
  const uso = c.usoPresupuesto
  const ancho = uso == null ? Math.min(c.porcentaje, 100) : Math.min(uso, 100)

  const guardar = async (e) => {
    e.preventDefault()
    const n = Number(valor)
    if (n > 0) {
      await onFijar(c.categoria.id, n)
      setEditando(false)
    }
  }

  return (
    <li className={`fila ${seleccionada ? 'sel' : ''}`}>
      <button type="button" className="fila-principal" onClick={onSeleccion} aria-pressed={seleccionada}>
        <span className="punto" style={{ background: info.color }} />
        <span className="fila-nombre">{info.nombre}</span>
        <span className="fila-monto">{dinero(c.total)}</span>
        <span className="fila-pct">{c.porcentaje.toFixed(0)}%</span>
      </button>

      <div className="barra" aria-hidden="true">
        <div className={`barra-relleno nivel-${c.nivel}`} style={{ width: `${ancho}%`, background: c.nivel === 'SIN_PRESUPUESTO' ? info.color : undefined }} />
      </div>

      <div className="fila-pie">
        {editando ? (
          <form onSubmit={guardar} className="mini-form">
            <label className="sr-only" htmlFor={`lim-${c.categoria.id}`}>Límite mensual de {info.nombre}</label>
            <input id={`lim-${c.categoria.id}`} type="number" min="1" step="1" placeholder="Límite mensual" value={valor}
              onChange={(e) => setValor(e.target.value)} autoFocus />
            <button type="submit" className="btn-mini">Guardar</button>
            <button type="button" className="btn-texto" onClick={() => setEditando(false)}>Cancelar</button>
          </form>
        ) : c.limite != null ? (
          <>
            <span className={`estado estado-${c.nivel}`}>
              {ETIQUETA_NIVEL[c.nivel]} · {dinero(c.total)} de {dinero(c.limite)}
              {c.nivel === 'EXCEDIDO' && ` (+${dinero(c.total - c.limite)})`}
            </span>
            <span className="acciones-mini">
              <button type="button" className="btn-texto" onClick={() => { setValor(c.limite); setEditando(true) }}>Cambiar</button>
              <button type="button" className="btn-texto" onClick={() => onQuitar(c.categoria.id)}>Quitar</button>
            </span>
          </>
        ) : (
          <button type="button" className="btn-texto" onClick={() => { setValor(''); setEditando(true) }}>
            + Poner límite mensual
          </button>
        )}
      </div>
    </li>
  )
}

export default function Categorias({ categorias, seleccion, onSeleccion, onFijar, onQuitar }) {
  return (
    <ul className="lista-cat">
      {categorias.map((c) => (
        <FilaCategoria
          key={c.categoria.id}
          c={c}
          seleccionada={seleccion === c.categoria.id}
          onSeleccion={() => onSeleccion(seleccion === c.categoria.id ? null : c.categoria.id)}
          onFijar={onFijar}
          onQuitar={onQuitar}
        />
      ))}
    </ul>
  )
}
