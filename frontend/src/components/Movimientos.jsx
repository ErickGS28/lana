import { dineroExacto, etiquetaFecha } from '../utils'

export default function Movimientos({ items, onEliminar }) {
  if (items.length === 0) {
    return <p className="vacio">Aún no hay movimientos aquí. Agrega el primero arriba.</p>
  }

  const grupos = []
  for (const m of items) {
    const ultimo = grupos[grupos.length - 1]
    if (ultimo && ultimo.fecha === m.fecha) ultimo.items.push(m)
    else grupos.push({ fecha: m.fecha, items: [m] })
  }

  return (
    <div className="movs">
      {grupos.map((g) => (
        <section key={g.fecha}>
          <h3 className="movs-fecha">{etiquetaFecha(g.fecha)}</h3>
          <ul>
            {g.items.map((m) => {
              const info = m.categoria
              const ingreso = m.tipo === 'INGRESO'
              return (
                <li key={m.id} className="mov">
                  <span className="punto" style={{ background: info.color }} />
                  <span className="mov-texto">
                    <span className="mov-concepto">{m.concepto}</span>
                    <span className="mov-cat">{info.nombre}</span>
                  </span>
                  <span className={`mov-monto ${ingreso ? 'ingreso' : ''}`}>
                    {ingreso ? '+' : '−'}{dineroExacto(m.monto)}
                  </span>
                  <button type="button" className="btn-borrar" aria-label={`Eliminar ${m.concepto}`} onClick={() => onEliminar(m)}>
                    <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" aria-hidden="true">
                      <path d="M6 6l12 12M18 6L6 18" />
                    </svg>
                  </button>
                </li>
              )
            })}
          </ul>
        </section>
      ))}
    </div>
  )
}
