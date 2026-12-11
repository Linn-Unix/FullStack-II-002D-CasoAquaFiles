import { render, screen } from '@testing-library/react'
import { describe, expect, it } from 'vitest'
import { simularApi } from '../test/simularApi'
import NotificacionesTable from './NotificacionesTable'

describe('NotificacionesTable', () => {
  it('muestra destinatario, evento, estado y detalle de los registros', async () => {
    simularApi({
      'GET /notificaciones': {
        cuerpo: [{
          id: 1,
          destinatario: 'felipe@aquachile.cl',
          evento: 'ENTREVISTA_REPROGRAMADA',
          estado: 'ERROR',
          idResend: null,
          error: 'Resend respondió HTTP 503.',
          fechaCreacion: '2026-12-10T12:00:00',
        }],
      },
    })

    render(<NotificacionesTable />)

    expect(await screen.findByText('felipe@aquachile.cl')).toBeInTheDocument()
    expect(screen.getByText('Entrevista reprogramada')).toBeInTheDocument()
    expect(screen.getByText('Error')).toBeInTheDocument()
    expect(screen.getByText('Resend respondió HTTP 503.')).toBeInTheDocument()
  })

  it('muestra el estado vacío cuando no hay registros', async () => {
    simularApi({ 'GET /notificaciones': { cuerpo: [] } })
    render(<NotificacionesTable />)
    expect(await screen.findByText(/todavía no hay notificaciones/i)).toBeInTheDocument()
  })

  it('muestra el error si no se puede cargar el historial', async () => {
    simularApi({})
    render(<NotificacionesTable />)
    expect(await screen.findByRole('alert')).toHaveTextContent(/ruta no simulada/i)
  })
})
