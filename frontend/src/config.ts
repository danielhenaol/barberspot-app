/**
 * Configuracion del frontend. Los valores salen de variables de entorno de Vite
 * (VITE_*), nunca se escriben claves aqui.
 *
 * - VITE_API_URL: direccion del backend. Vacia = mismo origen (proxy en desarrollo
 *   y reenvio de /api en produccion).
 * - VITE_RUTA_SALUD: ruta que responde 200 cuando el backend esta listo.
 */
export const config = {
  apiUrl: (import.meta.env.VITE_API_URL as string | undefined) ?? '',
  rutaSalud: (import.meta.env.VITE_RUTA_SALUD as string | undefined) ?? '/actuator/health',
}
