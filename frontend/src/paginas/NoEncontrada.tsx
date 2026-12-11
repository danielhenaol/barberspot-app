import { Link } from 'react-router-dom'

export function NoEncontrada() {
  return (
    <section>
      <h1>No encontramos esa página</h1>
      <p>Puede que el enlace esté mal escrito o que la página ya no exista.</p>
      <Link to="/" className="boton boton-principal">
        Ir al inicio
      </Link>
    </section>
  )
}
