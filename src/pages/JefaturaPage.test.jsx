import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import { simularApi } from '../test/simularApi'
import JefaturaPage from './JefaturaPage'

const panel = {
  postulaciones: 5,
  pendientes: 2,
  enProceso: 2,
  entrevistasAgendadas: 1,
  finalizadas: 1,
  plazoDias: 7,
  porResponsable: [
    { responsable: 'Andrea Vidal', asignados: 1, enProceso: 0, finalizados: 1, atrasados: 0 },
    { responsable: 'Luis Herrera', asignados: 2, enProceso: 2, finalizados: 0, atrasados: 1 },
  ],
  atrasados: [
    { id: 3, nombre: 'Javiera Muñoz', cargo: 'Técnico de Mantención', responsable: 'Luis Herrera', etapa: 'En proceso', diasEnEtapa: 9 },
  ],
  responsables: ['Andrea Vidal', 'Luis Herrera', 'Sin asignar'],
}

describe('JefaturaPage', () => {
  it('muestra indicadores, gráficos, carga por responsable y casos atrasados, sin botones para modificar', async () => {
    simularApi({ 'GET /dashboard/jefatura': { cuerpo: panel } })
    render(<JefaturaPage />)

    expect(await screen.findByText('Entrevistas agendadas')).toBeInTheDocument()
    expect(screen.getByText(/solo consulta/i)).toBeInTheDocument()
    expect(screen.getByRole('heading', { name: 'Solicitudes por etapa' })).toBeInTheDocument()
    expect(screen.getByRole('heading', { name: 'Carga de trabajo por responsable' })).toBeInTheDocument()

    const atrasados = screen.getByRole('region', { name: /casos atrasados/i })
    expect(within(atrasados).getByText('Javiera Muñoz')).toBeInTheDocument()
    expect(within(atrasados).getByText(/más de 7 días/i)).toBeInTheDocument()
    expect(screen.getByText('1 atrasado(s)')).toBeInTheDocument()

    // Solo consulta: no hay acciones de edición.
    expect(screen.queryByRole('button', { name: /aprobar|rechazar|derivar|guardar|eliminar|editar/i })).not.toBeInTheDocument()
  })

  it('envía los filtros al backend y los puede limpiar', async () => {
    const usuario = userEvent.setup()
    const fetchFalso = simularApi({ 'GET /dashboard/jefatura': { cuerpo: panel } })
    render(<JefaturaPage />)
    await screen.findByText('Entrevistas agendadas')

    await usuario.selectOptions(screen.getByLabelText('Responsable'), 'Luis Herrera')
    await usuario.selectOptions(screen.getByLabelText('Etapa'), 'En proceso')
    await waitFor(() => {
      const url = fetchFalso.mock.calls.at(-1)[0]
      expect(url).toContain('responsable=Luis+Herrera')
      expect(url).toContain('etapa=En+proceso')
    })

    await usuario.click(screen.getByRole('button', { name: /limpiar filtros/i }))
    await waitFor(() => expect(fetchFalso.mock.calls.at(-1)[0]).toMatch(/\/dashboard\/jefatura$/))
  })

  it('avisa cuando no hay casos atrasados ni solicitudes', async () => {
    simularApi({
      'GET /dashboard/jefatura': {
        cuerpo: { ...panel, postulaciones: 0, pendientes: 0, enProceso: 0, entrevistasAgendadas: 0, finalizadas: 0, porResponsable: [], atrasados: [] },
      },
    })
    render(<JefaturaPage />)

    expect(await screen.findByText(/no hay casos atrasados/i)).toBeInTheDocument()
    expect(screen.getByText(/sin solicitudes para estos filtros/i)).toBeInTheDocument()
  })

  it('muestra el error si la API falla', async () => {
    simularApi({ 'GET /dashboard/jefatura': { status: 400, cuerpo: { mensaje: 'La fecha "desde" no puede ser posterior a la fecha "hasta".' } } })
    render(<JefaturaPage />)

    expect(await screen.findByRole('alert')).toBeInTheDocument()
  })
})
