import { Link } from 'react-router-dom'

interface Props {
  titulo: string
}

/** Pantalla provisional de las secciones que se construyen en las siguientes ramas. */
export function Proximamente({ titulo }: Props) {
  return (
    <section>
      <h1>{titulo}</h1>
      <p>Esta sección estará disponible muy pronto.</p>
      <Link to="/" className="boton boton-secundario">
        Volver al inicio
      </Link>
    </section>
  )
}
