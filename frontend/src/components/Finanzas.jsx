import { useCallback, useEffect, useState } from 'react'
import { api } from '../api'
import { dinero, mesActual, moverMes, nombreMes } from '../utils'
import Cabecera from './Cabecera'
import Donut from './Donut'
import Categorias from './Categorias'
import Formulario from './Formulario'
import Movimientos from './Movimientos'

/** Frases cortas con lo más importante del mes. */
function Insights({ resumen }) {
  const { gastos, gastosMesAnterior, categorias } = resumen
  const lineas = []
  const top = categorias[0]
  if (top && top.total > 0) {
    lineas.push(<>Tu mayor gasto es <b>{top.categoria.nombre}</b>: {top.porcentaje.toFixed(0)}% de lo que gastaste.</>)
  }
  if (gastosMesAnterior > 0) {
    const dif = gastos - gastosMesAnterior
    const pct = Math.abs((dif / gastosMesAnterior) * 100).toFixed(0)
    lineas.push(dif > 0
      ? <>Llevas <b className="mal">{dinero(dif)} más</b> que el mes pasado ({pct}% arriba).</>
      : <>Llevas <b className="bien">{dinero(-dif)} menos</b> que el mes pasado ({pct}% abajo).</>)
  }
  const excedidas = categorias.filter((c) => c.nivel === 'EXCEDIDO')
  const cerca = categorias.filter((c) => c.nivel === 'CERCA')
  if (excedidas.length) {
    lineas.push(<>Te pasaste en: <b className="mal">{excedidas.map((c) => c.categoria.nombre).join(', ')}</b>.</>)
  }
  if (cerca.length) {
    lineas.push(<>Casi llegas al límite en: <b className="aviso">{cerca.map((c) => c.categoria.nombre).join(', ')}</b>.</>)
  }
  if (!lineas.length) return null
  return (
    <ul className="insights" aria-label="Lo que debes saber">
      {lineas.map((l, i) => <li key={i}>{l}</li>)}
    </ul>
  )
}

/** Pantalla del rol USUARIO: sus ingresos, gastos y presupuestos. */
export default function Finanzas({ usuario, onSalir }) {
  const [mes, setMes] = useState(mesActual())
  const [resumen, setResumen] = useState(null)
  const [movs, setMovs] = useState([])
  const [catalogo, setCatalogo] = useState([])
  const [seleccion, setSeleccion] = useState(null) // id de la categoría filtrada
  const [error, setError] = useState('')

  const cargar = useCallback(async () => {
    try {
      const [r, m] = await Promise.all([api.resumen(mes), api.movimientos(mes, seleccion)])
      setResumen(r)
      setMovs(m)
      setError('')
    } catch (e) {
      setError(e.message)
    }
  }, [mes, seleccion])

  useEffect(() => { cargar() }, [cargar])
  useEffect(() => { api.categorias().then(setCatalogo).catch((e) => setError(e.message)) }, [])

  const cambiarMes = (delta) => { setSeleccion(null); setMes(moverMes(mes, delta)) }

  const crear = async (m) => {
    try {
      await api.crear(m)
      const mesMov = m.fecha.slice(0, 7)
      if (mesMov !== mes) { setSeleccion(null); setMes(mesMov) } else await cargar()
      return true
    } catch (e) {
      setError(e.message)
      return false
    }
  }

  const accion = async (fn) => {
    try { await fn(); await cargar() } catch (e) { setError(e.message) }
  }

  const eliminar = (m) => {
    if (window.confirm(`¿Eliminar "${m.concepto}"?`)) accion(() => api.eliminar(m.id))
  }

  const conGasto = resumen ? resumen.categorias.filter((c) => c.total > 0) : []
  const esMesActual = mes === mesActual()
  const filtro = catalogo.find((c) => c.id === seleccion)

  return (
    <div className="app">
      <Cabecera usuario={usuario} onSalir={onSalir}>
        <nav className="mes" aria-label="Cambiar de mes">
          <button type="button" onClick={() => cambiarMes(-1)} aria-label="Mes anterior">‹</button>
          <span aria-live="polite">{nombreMes(mes)}</span>
          <button type="button" onClick={() => cambiarMes(1)} aria-label="Mes siguiente" disabled={esMesActual}>›</button>
        </nav>
      </Cabecera>

      {error && <div className="error" role="alert">{error}</div>}

      {!resumen ? (
        <p className="vacio">Cargando…</p>
      ) : (
        <>
          <section className="tarjetas" aria-label="Resumen del mes">
            <div className="tarjeta">
              <span>Ingresos</span>
              <strong className="bien">{dinero(resumen.ingresos)}</strong>
            </div>
            <div className="tarjeta">
              <span>Gastos</span>
              <strong>{dinero(resumen.gastos)}</strong>
            </div>
            <div className="tarjeta destacada">
              <span>Te queda</span>
              <strong className={resumen.balance < 0 ? 'mal' : ''}>{dinero(resumen.balance)}</strong>
            </div>
          </section>

          <Insights resumen={resumen} />

          <div className="columnas">
            <section className="panel" aria-labelledby="t-cat">
              <h2 id="t-cat">¿A dónde se va tu lana?</h2>
              {conGasto.length > 0 ? (
                <Donut datos={conGasto} total={resumen.gastos} seleccion={seleccion} onSeleccion={setSeleccion} />
              ) : (
                <p className="vacio">Sin gastos este mes. ¡Buen comienzo!</p>
              )}
              <Categorias
                categorias={resumen.categorias}
                seleccion={seleccion}
                onSeleccion={setSeleccion}
                onFijar={(c, l) => accion(() => api.fijarPresupuesto(c, l))}
                onQuitar={(c) => accion(() => api.quitarPresupuesto(c))}
              />
            </section>

            <div className="derecha">
              <section className="panel" aria-labelledby="t-nuevo">
                <h2 id="t-nuevo">Nuevo movimiento</h2>
                <Formulario categorias={catalogo} onCrear={crear} />
              </section>

              <section className="panel" aria-labelledby="t-movs">
                <div className="panel-cab">
                  <h2 id="t-movs">Movimientos</h2>
                  {filtro && (
                    <button type="button" className="filtro" onClick={() => setSeleccion(null)}>
                      {filtro.nombre} ×
                    </button>
                  )}
                </div>
                <Movimientos items={movs} onEliminar={eliminar} />
              </section>
            </div>
          </div>
        </>
      )}
    </div>
  )
}