import Logo from './Logo'

/** Encabezado común: marca a la izquierda, contenido extra (children) y usuario con botón de salir. */
export default function Cabecera({ usuario, onSalir, children }) {
  return (
    <header className="cabecera">
      <div className="marca">
        <Logo />
        <div>
          <h1>Lana</h1>
          <p>Sabe a dónde se va tu lana</p>
        </div>
      </div>
      {children}
      <div className="usuario">
        <span>
          {usuario.nombre}
          {usuario.rol === 'SUPERADMIN' && <em className="etiqueta">SuperAdmin</em>}
        </span>
        <button type="button" className="btn-texto" onClick={onSalir}>Salir</button>
      </div>
    </header>
  )
}