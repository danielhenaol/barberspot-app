import type { EstadoServidor as Estado } from '../servicios/esperarServidor'

interface Props {
  estado: Estado
  alReintentar: () => void
}

/** Aviso visible solo cuando el servidor esta despertando o no responde. */
export function EstadoServidor({ estado, alReintentar }: Props) {
  if (estado === 'despertando') {
    return (
      <div className="aviso aviso-espera" role="status">
        <strong>Estamos despertando el servidor.</strong> Puede tardar hasta un minuto la primera
        vez. No cierres la página, se actualiza sola.
      </div>
    )
  }

  if (estado === 'sin-conexion') {
    return (
      <div className="aviso aviso-error" role="alert">
        <p>
          <strong>No pudimos conectar con el servidor.</strong> Revisa tu conexión e inténtalo de
          nuevo.
        </p>
        <button type="button" className="boton boton-secundario" onClick={alReintentar}>
          Reintentar
        </button>
      </div>
    )
  }

  return null
}
