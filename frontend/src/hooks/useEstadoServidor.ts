import { useCallback, useEffect, useState } from 'react'

import { config } from '../config'
import { esperarServidor, type EstadoServidor } from '../servicios/esperarServidor'

/** Comprueba al abrir la pagina si el backend esta despierto y expone el estado. */
export function useEstadoServidor() {
  const [estado, setEstado] = useState<EstadoServidor>('comprobando')
  const [intentoManual, setIntentoManual] = useState(0)

  useEffect(() => {
    const control = new AbortController()
    void esperarServidor({
      url: `${config.apiUrl}${config.rutaSalud}`,
      alCambiarEstado: setEstado,
      senal: control.signal,
    })
    return () => control.abort()
  }, [intentoManual])

  const reintentar = useCallback(() => setIntentoManual((n) => n + 1), [])

  return { estado, reintentar }
}
