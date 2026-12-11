import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router-dom'
import { describe, expect, it } from 'vitest'

import { Encabezado } from './Encabezado'

const mostrar = () =>
  render(
    <MemoryRouter>
      <Encabezado />
    </MemoryRouter>,
  )

describe('Encabezado', () => {
  it('muestra la marca y los enlaces principales', () => {
    mostrar()

    expect(screen.getByRole('link', { name: /BarberSpot/ })).toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'Reservar cita' })).toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'Ingresar' })).toBeInTheDocument()
  })

  it('el boton de menu abre y cierra el menu en el celular', async () => {
    mostrar()
    const boton = screen.getByRole('button', { name: 'Menú' })
    expect(boton).toHaveAttribute('aria-expanded', 'false')

    await userEvent.click(boton)
    expect(screen.getByRole('button', { name: 'Cerrar' })).toHaveAttribute('aria-expanded', 'true')

    await userEvent.click(screen.getByRole('link', { name: 'Ingresar' }))
    expect(screen.getByRole('button', { name: 'Menú' })).toHaveAttribute('aria-expanded', 'false')
  })
})
