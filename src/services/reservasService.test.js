import { describe, expect, it } from 'vitest'
import { simularApi } from '../test/simularApi'
import { buscarReserva, crearReserva, reprogramarReserva } from './reservasService'

describe('reservasService', () => {
  it('consulta la reserva del candidato y devuelve null si no tiene', async () => {
    const fetchFalso = simularApi({ 'GET /reservas': { cuerpo: [{ id: 3 }] } })
    expect(await buscarReserva(7)).toEqual({ id: 3 })
    expect(fetchFalso.mock.calls[0][0]).toContain('/reservas?candidatoId=7')

    simularApi({ 'GET /reservas': { cuerpo: [] } })
    expect(await buscarReserva(7)).toBeNull()
  })

  it('crea y reprograma con POST y PUT', async () => {
    const fetchFalso = simularApi({
      'POST /reservas': { status: 201, cuerpo: { id: 3, estado: 'AGENDADA' } },
      'PUT /reservas/3': { cuerpo: { id: 3, estado: 'REPROGRAMADA' } },
    })
    expect((await crearReserva({ candidatoId: 7 })).estado).toBe('AGENDADA')
    expect((await reprogramarReserva(3, { inicio: '2099-12-01T10:00:00' })).estado).toBe('REPROGRAMADA')
    expect(fetchFalso.mock.calls[1][1].method).toBe('PUT')
  })
})
