/**
 * Los servicios gratuitos se apagan cuando no tienen visitas y tardan en despertar.
 * Esta funcion consulta el backend con reintentos y va informando en que estado esta,
 * para que la pantalla le explique al usuario que debe esperar un momento.
 */
export type EstadoServidor = 'comprobando' | 'despertando' | 'listo' | 'sin-conexion'

export interface OpcionesEsperaServidor {
  /** Direccion completa de la ruta de salud del backend. */
  url: string
  alCambiarEstado: (estado: EstadoServidor) => void
  /** Cantidad maxima de intentos antes de rendirse. */
  maxIntentos?: number
  /** Tiempo maximo de cada intento, en milisegundos. */
  tiempoPorIntentoMs?: number
  /** Para poder cancelar (por ejemplo, al salir de la pantalla). */
  senal?: AbortSignal
  /** Se inyectan en las pruebas; en produccion se usan los del navegador. */
  fetchFn?: typeof fetch
  dormir?: (ms: number) => Promise<void>
}

const dormirReal = (ms: number) => new Promise<void>((resolver) => setTimeout(resolver, ms))

/** Espera creciente entre intentos: 1,5 s, 3 s, 6 s y luego 8 s como maximo. */
export function esperaEntreIntentos(intento: number): number {
  return Math.min(1500 * 2 ** intento, 8000)
}

export async function esperarServidor(opciones: OpcionesEsperaServidor): Promise<void> {
  const {
    url,
    alCambiarEstado,
    maxIntentos = 12,
    tiempoPorIntentoMs = 10_000,
    senal,
    fetchFn = fetch,
    dormir = dormirReal,
  } = opciones

  alCambiarEstado('comprobando')

  for (let intento = 0; intento < maxIntentos; intento++) {
    if (senal?.aborted) return

    try {
      const respuesta = await fetchFn(url, { signal: AbortSignal.timeout(tiempoPorIntentoMs) })
      if (respuesta.ok) {
        if (!senal?.aborted) alCambiarEstado('listo')
        return
      }
    } catch {
      // Sin respuesta: el servidor probablemente esta despertando. Se reintenta.
    }

    if (senal?.aborted) return
    alCambiarEstado('despertando')
    if (intento < maxIntentos - 1) await dormir(esperaEntreIntentos(intento))
  }

  if (!senal?.aborted) alCambiarEstado('sin-conexion')
}
