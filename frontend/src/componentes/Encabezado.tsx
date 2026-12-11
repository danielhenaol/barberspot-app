import { useState } from 'react'
import { NavLink } from 'react-router-dom'

const ENLACES = [
  { ruta: '/', texto: 'Inicio' },
  { ruta: '/reservar', texto: 'Reservar cita' },
  { ruta: '/ingresar', texto: 'Ingresar' },
]

/** Encabezado con menu que se pliega en pantallas pequenas. */
export function Encabezado() {
  const [menuAbierto, setMenuAbierto] = useState(false)

  return (
    <header className="encabezado">
      <div className="encabezado-contenido contenedor">
        <NavLink to="/" className="marca" onClick={() => setMenuAbierto(false)}>
          <span className="marca-poste" aria-hidden="true" />
          BarberSpot
        </NavLink>

        <button
          type="button"
          className="boton-menu"
          aria-expanded={menuAbierto}
          aria-controls="menu-principal"
          onClick={() => setMenuAbierto((abierto) => !abierto)}
        >
          {menuAbierto ? 'Cerrar' : 'Menú'}
        </button>

        <nav
          id="menu-principal"
          className={`menu ${menuAbierto ? 'menu-abierto' : ''}`}
          aria-label="Principal"
        >
          {ENLACES.map((enlace) => (
            <NavLink
              key={enlace.ruta}
              to={enlace.ruta}
              end={enlace.ruta === '/'}
              className="enlace-menu"
              onClick={() => setMenuAbierto(false)}
            >
              {enlace.texto}
            </NavLink>
          ))}
        </nav>
      </div>
      <div className="cinta-poste" aria-hidden="true" />
    </header>
  )
}
