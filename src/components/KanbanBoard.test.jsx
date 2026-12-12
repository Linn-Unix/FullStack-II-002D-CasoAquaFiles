import { useState } from 'react'
import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import { ESTADOS } from '../data/candidatos'
import KanbanBoard from './KanbanBoard'

const candidatoInicial = {
  id: 77,
  nombre: 'Renata Test',
  cargo: 'Técnica acuícola',
  estado: ESTADOS.REVISION,
  estadoApi: 'REVISION',
  fechaSolicitud: new Date().toISOString(),
  responsable: '',
}

function TableroInteractivo({ alCambiarEstado = vi.fn(async () => true) }) {
  const [candidatos, setCandidatos] = useState([candidatoInicial])

  async function cambiarEstado(id, cambios) {
    const resultado = await alCambiarEstado(id, cambios)
    if (resultado) {
      setCandidatos((actuales) => actuales.map((candidato) =>
        candidato.id === id ? { ...candidato, ...cambios } : candidato,
      ))
    }
    return resultado
  }

  return (
    <KanbanBoard
      candidatos={candidatos}
      evaluadores={['Luis Herrera']}
      alCambiarEstado={cambiarEstado}
    />
  )
}

describe('KanbanBoard', () => {
  it('llama a la API y mueve una tarjeta solo cuando la transición se confirma', async () => {
    const usuario = userEvent.setup()
    const alCambiarEstado = vi.fn(async () => true)
    render(<TableroInteractivo alCambiarEstado={alCambiarEstado} />)

    await usuario.click(screen.getByRole('button', { name: 'Aprobar' }))

    expect(alCambiarEstado).toHaveBeenCalledWith(77, { estado: ESTADOS.APROBADO })
    await waitFor(() => {
      expect(within(screen.getByRole('region', { name: 'Columna En proceso' }))
        .getByText('Renata Test')).toBeInTheDocument()
    })
    expect(within(screen.getByRole('region', { name: 'Columna Pendiente' }))
      .queryByText('Renata Test')).not.toBeInTheDocument()
  })

  it('mantiene la tarjeta y explica el rechazo de una transición inválida', async () => {
    const usuario = userEvent.setup()
    render(<TableroInteractivo alCambiarEstado={vi.fn(async () => false)} />)

    await usuario.click(screen.getByRole('button', { name: 'Aprobar' }))

    expect(await screen.findByRole('alert')).toHaveTextContent(/reglas de transición/i)
    expect(within(screen.getByRole('region', { name: 'Columna Pendiente' }))
      .getByText('Renata Test')).toBeInTheDocument()
  })
})
