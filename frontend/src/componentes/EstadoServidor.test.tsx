import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'

import { EstadoServidor } from './EstadoServidor'

describe('EstadoServidor', () => {
  it('no muestra nada cuando el servidor esta listo', () => {
    const { container } = render(<EstadoServidor estado="listo" alReintentar={() => {}} />)
    expect(container).toBeEmptyDOMElement()
  })

  it('explica que el servidor esta despertando', () => {
    render(<EstadoServidor estado="despertando" alReintentar={() => {}} />)
    expect(screen.getByRole('status')).toHaveTextContent('despertando el servidor')
  })

  it('ofrece reintentar cuando no hay conexion', async () => {
    const alReintentar = vi.fn()
    render(<EstadoServidor estado="sin-conexion" alReintentar={alReintentar} />)

    expect(screen.getByRole('alert')).toBeInTheDocument()
    await userEvent.click(screen.getByRole('button', { name: 'Reintentar' }))
    expect(alReintentar).toHaveBeenCalledTimes(1)
  })
})
