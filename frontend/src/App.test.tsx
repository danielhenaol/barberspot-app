import { render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import App from './App'

describe('App', () => {
  beforeEach(() => {
    // El servidor responde bien, asi no se muestra ningun aviso.
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue({ ok: true }))
  })

  afterEach(() => vi.unstubAllGlobals())

  it('muestra la portada con el boton para reservar', () => {
    render(
      <MemoryRouter>
        <App />
      </MemoryRouter>,
    )

    expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent('Tu cita en la barbería')
    expect(screen.getByRole('link', { name: 'Reservar mi cita' })).toHaveAttribute(
      'href',
      '/reservar',
    )
  })

  it('muestra una pagina de error amable en rutas que no existen', () => {
    render(
      <MemoryRouter initialEntries={['/no-existe']}>
        <App />
      </MemoryRouter>,
    )

    expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent('No encontramos esa página')
  })
})
