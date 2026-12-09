import { useState } from 'react'
import Cabecera from './Cabecera'
import AdminCategorias from './AdminCategorias'
import AdminUsuarios from './AdminUsuarios'

/** Panel del SuperAdmin: catálogo de categorías y usuarios. */
export default function Admin({ usuario, onSalir }) {
  const [tab, setTab] = useState('categorias')
  return (
    <div className="app">
      <Cabecera usuario={usuario} onSalir={onSalir} />
      <div className="segmentos tabs" role="tablist" aria-label="Administración">
        <button type="button" role="tab" aria-selected={tab === 'categorias'}
          className={tab === 'categorias' ? 'activo' : ''} onClick={() => setTab('categorias')}>
          Categorías
        </button>
        <button type="button" role="tab" aria-selected={tab === 'usuarios'}
          className={tab === 'usuarios' ? 'activo' : ''} onClick={() => setTab('usuarios')}>
          Usuarios
        </button>
      </div>
      {tab === 'categorias' ? <AdminCategorias /> : <AdminUsuarios usuarioActual={usuario} />}
    </div>
  )
}