import { cleanup, render, screen } from '@testing-library/react'
import { afterEach, describe, expect, it } from 'vitest'
import { guardarSesion } from '../services/sesion'
import { simularApi } from '../test/simularApi'
import BitacoraCandidato from './BitacoraCandidato'

afterEach(() => {
  cleanup()
  localStorage.clear()
})

describe('BitacoraCandidato', () => {
  it('muestra las acciones registradas para un candidato', async () => {
    guardarSesion({ token: 'token-de-prueba', usuario: 'analista', rol: 'ANALISTA' })
    simularApi({
      'GET /candidatos/7/bitacora': {
        cuerpo: [{
          id: 1,
          accion: 'CAMBIO_ESTADO',
          estadoAnterior: 'REVISION',
          estadoNuevo: 'APROBADO',
          usuarioResponsable: 'analista',
          fecha: '2026-12-09T10:00:00',
        }],
      },
    })

    render(<BitacoraCandidato candidatoId={7} />)

    expect(await screen.findByText('Cambio de estado')).toBeInTheDocument()
    expect(screen.getByText('REVISION → APROBADO')).toBeInTheDocument()
    expect(screen.getByText(/analista/)).toBeInTheDocument()
  })

  it('explica que la bitácora requiere sesión', () => {
    localStorage.clear()

    render(<BitacoraCandidato candidatoId={7} />)

    expect(screen.getByText(/inicia sesión/i)).toBeInTheDocument()
  })
})
