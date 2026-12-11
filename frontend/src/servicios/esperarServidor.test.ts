import { describe, expect, it, vi } from 'vitest'

import { esperarServidor, esperaEntreIntentos, type EstadoServidor } from './esperarServidor'

const respuesta = (ok: boolean) => ({ ok }) as Response

describe('esperarServidor', () => {
  it('queda en "listo" si el servidor responde de inmediato', async () => {
    const estados: EstadoServidor[] = []
    const fetchFn = vi.fn().mockResolvedValue(respuesta(true))

    await esperarServidor({ url: '/salud', alCambiarEstado: (e) => estados.push(e), fetchFn })

    expect(estados).toEqual(['comprobando', 'listo'])
    expect(fetchFn).toHaveBeenCalledTimes(1)
  })

  it('avisa que esta despertando y reintenta hasta que responde', async () => {
    const estados: EstadoServidor[] = []
    const fetchFn = vi
      .fn()
      .mockRejectedValueOnce(new Error('sin respuesta'))
      .mockResolvedValueOnce(respuesta(false))
      .mockResolvedValueOnce(respuesta(true))
    const dormir = vi.fn().mockResolvedValue(undefined)

    await esperarServidor({
      url: '/salud',
      alCambiarEstado: (e) => estados.push(e),
      fetchFn,
      dormir,
    })

    expect(estados).toContain('despertando')
    expect(estados.at(-1)).toBe('listo')
    expect(fetchFn).toHaveBeenCalledTimes(3)
    expect(dormir).toHaveBeenCalledTimes(2)
  })

  it('se rinde con "sin-conexion" despues del maximo de intentos', async () => {
    const estados: EstadoServidor[] = []
    const fetchFn = vi.fn().mockRejectedValue(new Error('caido'))

    await esperarServidor({
      url: '/salud',
      alCambiarEstado: (e) => estados.push(e),
      fetchFn,
      dormir: () => Promise.resolve(),
      maxIntentos: 3,
    })

    expect(fetchFn).toHaveBeenCalledTimes(3)
    expect(estados.at(-1)).toBe('sin-conexion')
  })

  it('deja de intentar si se cancela', async () => {
    const control = new AbortController()
    const estados: EstadoServidor[] = []
    const fetchFn = vi.fn().mockImplementation(() => {
      control.abort()
      return Promise.reject(new Error('caido'))
    })

    await esperarServidor({
      url: '/salud',
      alCambiarEstado: (e) => estados.push(e),
      fetchFn,
      dormir: () => Promise.resolve(),
      senal: control.signal,
    })

    expect(fetchFn).toHaveBeenCalledTimes(1)
    expect(estados).not.toContain('sin-conexion')
  })
})

describe('esperaEntreIntentos', () => {
  it('crece y nunca pasa de 8 segundos', () => {
    expect(esperaEntreIntentos(0)).toBe(1500)
    expect(esperaEntreIntentos(1)).toBe(3000)
    expect(esperaEntreIntentos(2)).toBe(6000)
    expect(esperaEntreIntentos(10)).toBe(8000)
  })
})
