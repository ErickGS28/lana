import { dinero } from '../utils'

const R = 74
const C = 2 * Math.PI * R

/** Dona de gastos por categoría. `datos`: [{ categoria, total }] con total > 0. */
export default function Donut({ datos, total, seleccion, onSeleccion }) {
  let acumulado = 0
  return (
    <div className="donut">
      <svg viewBox="0 0 200 200" role="img" aria-label={`Gastos del mes: ${dinero(total)}`}>
        <circle cx="100" cy="100" r={R} className="donut-fondo" />
        {datos.map((d) => {
          const largo = (d.total / total) * C
          const el = (
            <circle
              key={d.categoria.id}
              cx="100"
              cy="100"
              r={R}
              fill="none"
              stroke={d.categoria.color}
              strokeWidth={seleccion === d.categoria.id ? 26 : 20}
              strokeDasharray={`${Math.max(largo - 2, 0.5)} ${C}`}
              strokeDashoffset={-acumulado}
              transform="rotate(-90 100 100)"
              className={`donut-seg ${seleccion && seleccion !== d.categoria.id ? 'atenuado' : ''}`}
              onClick={() => onSeleccion(seleccion === d.categoria.id ? null : d.categoria.id)}
            >
              <title>{`${d.categoria.nombre}: ${dinero(d.total)}`}</title>
            </circle>
          )
          acumulado += largo
          return el
        })}
      </svg>
      <div className="donut-centro">
        <span>Gastaste</span>
        <strong>{dinero(total)}</strong>
      </div>
    </div>
  )
}
