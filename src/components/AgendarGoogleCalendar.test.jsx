import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { guardarSesion } from '../services/sesion'
import AgendarGoogleCalendar from './AgendarGoogleCalendar'

const candidato = { id: 11, candidatoId: 7, nombre: 'Tomás Fuentes', correo: 'tomas@correo.cl', cargo: 'Técnico Acuícola', fechaEntrevista: '2099-12-01' }

const reservaGuardada = {
  id: 3,
  candidatoId: 7,
  eventoId: 'evento-1',
  inicio: '2099-12-01T10:00:00',
  duracionMinutos: 30,
  participantes: ['tomas@correo.cl', 'luis.herrera.eft@aquachile.cl'],
  urlMeet: 'https://meet.google.com/abc',
  urlEvento: 'https://calendar.google.com/evento',
  estado: 'AGENDADA',
}

function simularGoogle() {
  window.google = { accounts: { oauth2: { initTokenClient: (config) => ({ requestAccessToken: () => config.callback({ access_token: 't' }) }) } } }
}

// Un solo fetch falso para Google y para la API de AquaFiles, según la URL y el método.
function simularFetch(respuestas) {
  const fetchFalso = vi.fn(async (url, opciones = {}) => {
    const metodo = opciones.method ?? 'GET'
    const clave = Object.keys(respuestas).find((patron) => {
      const [m, fragmento] = patron.split(' ')
      return m === metodo && url.includes(fragmento)
    })
    const { status = 200, cuerpo } = clave ? respuestas[clave] : { status: 404, cuerpo: { mensaje: 'No simulada' } }
    return { ok: status < 400, status, json: async () => cuerpo, text: async () => JSON.stringify(cuerpo) }
  })
  vi.stubGlobal('fetch', fetchFalso)
  return fetchFalso
}

function cuerpoDe(fetchFalso, metodo, fragmento) {
  const llamada = fetchFalso.mock.calls.find(([url, opciones = {}]) => (opciones.method ?? 'GET') === metodo && url.includes(fragmento))
  return JSON.parse(llamada[1].body)
}

beforeEach(() => {
  vi.stubEnv('VITE_GOOGLE_CLIENT_ID', 'id-de-prueba')
})

afterEach(() => {
  delete window.google
  localStorage.clear()
})

describe('AgendarGoogleCalendar', () => {
  it('avisa si Google Calendar no está configurado', () => {
    vi.stubEnv('VITE_GOOGLE_CLIENT_ID', '')
    render(<AgendarGoogleCalendar candidato={candidato} />)
    expect(screen.getByText(/no está configurado/i)).toBeInTheDocument()
  })

  it('sin sesión (modo demostración) crea el evento y muestra los enlaces de Calendar y Meet', async () => {
    const usuario = userEvent.setup()
    simularGoogle()
    simularFetch({ 'POST googleapis.com': { cuerpo: { id: 'evento-1', htmlLink: 'https://calendar/evento', hangoutLink: 'https://meet/abc' } } })
    render(<AgendarGoogleCalendar candidato={candidato} />)

    expect(screen.getByLabelText(/fecha y hora/i)).toHaveValue('2099-12-01T10:00')
    expect(screen.getByLabelText(/participantes/i)).toHaveValue('tomas@correo.cl')
    await usuario.click(screen.getByRole('button', { name: /crear evento/i }))

    expect(await screen.findByRole('status')).toHaveTextContent('Entrevista creada en Google Calendar.')
    expect(screen.getByRole('link', { name: /entrar a google meet/i })).toHaveAttribute('href', 'https://meet/abc')
  })

  it('con sesión guarda la reserva en AquaFiles con el evento, la hora, los invitados y Meet', async () => {
    const usuario = userEvent.setup()
    guardarSesion({ token: 'token', usuario: 'evaluador', nombre: 'Luis Herrera', rol: 'psicologo' })
    simularGoogle()
    const fetchFalso = simularFetch({
      'GET /reservas': { cuerpo: [] },
      'POST googleapis.com': { cuerpo: { id: 'evento-1', htmlLink: 'https://calendar.google.com/evento', hangoutLink: 'https://meet.google.com/abc' } },
      'POST /reservas': { status: 201, cuerpo: { ...reservaGuardada, inicio: '2099-12-02T11:30:00' } },
    })
    const alCambiarFecha = vi.fn()
    render(<AgendarGoogleCalendar candidato={candidato} alCambiarFecha={alCambiarFecha} />)

    await usuario.clear(screen.getByLabelText(/fecha y hora/i))
    await usuario.type(screen.getByLabelText(/fecha y hora/i), '2099-12-02T11:30')
    await usuario.type(screen.getByLabelText(/participantes/i), ', luis.herrera.eft@aquachile.cl')
    await usuario.click(screen.getByRole('button', { name: /crear evento/i }))

    expect(await screen.findByText(/guardada en AquaFiles/i)).toBeInTheDocument()
    expect(cuerpoDe(fetchFalso, 'POST', 'googleapis.com').attendees).toEqual([
      { email: 'tomas@correo.cl' }, { email: 'luis.herrera.eft@aquachile.cl' },
    ])
    expect(cuerpoDe(fetchFalso, 'POST', '/reservas')).toMatchObject({
      candidatoId: 7,
      eventoId: 'evento-1',
      inicio: '2099-12-02T11:30:00',
      urlMeet: 'https://meet.google.com/abc',
    })
    // La entrevista quedó otro día: la ficha actualiza la fecha.
    expect(alCambiarFecha).toHaveBeenCalledWith('2099-12-02')
    expect(screen.getByRole('button', { name: /reprogramar entrevista/i })).toBeInTheDocument()
  })

  it('muestra la reserva guardada y la reprograma en Google y en AquaFiles', async () => {
    const usuario = userEvent.setup()
    guardarSesion({ token: 'token', usuario: 'evaluador', nombre: 'Luis Herrera', rol: 'psicologo' })
    simularGoogle()
    const fetchFalso = simularFetch({
      'GET /reservas': { cuerpo: [reservaGuardada] },
      'PATCH googleapis.com': { cuerpo: { id: 'evento-1', hangoutLink: 'https://meet.google.com/abc' } },
      'PUT /reservas/3': { cuerpo: { ...reservaGuardada, inicio: '2099-12-01T15:00:00', estado: 'REPROGRAMADA' } },
    })
    render(<AgendarGoogleCalendar candidato={candidato} />)

    expect(await screen.findByLabelText('Reserva guardada')).toHaveTextContent('Agendada')
    expect(screen.getByLabelText(/participantes/i)).toHaveValue('tomas@correo.cl, luis.herrera.eft@aquachile.cl')

    await usuario.clear(screen.getByLabelText(/fecha y hora/i))
    await usuario.type(screen.getByLabelText(/fecha y hora/i), '2099-12-01T15:00')
    await usuario.click(screen.getByRole('button', { name: /reprogramar entrevista/i }))

    expect(await screen.findByText(/entrevista reprogramada/i)).toBeInTheDocument()
    expect(screen.getByLabelText('Reserva guardada')).toHaveTextContent('Reprogramada')
    const urlPatch = fetchFalso.mock.calls.find(([, opciones = {}]) => opciones.method === 'PATCH')[0]
    expect(urlPatch).toContain('/events/evento-1?sendUpdates=all')
    expect(cuerpoDe(fetchFalso, 'PUT', '/reservas/3')).toMatchObject({ inicio: '2099-12-01T15:00:00' })
  })

  it('avisa si Google creó el evento pero AquaFiles no lo pudo guardar', async () => {
    const usuario = userEvent.setup()
    guardarSesion({ token: 'token', usuario: 'evaluador', nombre: 'Luis Herrera', rol: 'psicologo' })
    simularGoogle()
    simularFetch({
      'GET /reservas': { cuerpo: [] },
      'POST googleapis.com': { cuerpo: { id: 'evento-1', htmlLink: 'https://calendar.google.com/evento' } },
      'POST /reservas': { status: 409, cuerpo: { mensaje: 'Este candidato ya tiene una entrevista reservada.' } },
    })
    render(<AgendarGoogleCalendar candidato={candidato} />)

    await usuario.click(screen.getByRole('button', { name: /crear evento/i }))
    expect(await screen.findByRole('status')).toHaveTextContent(/se creó en Google Calendar, pero no se pudo guardar/i)
  })

  it('valida los correos de los participantes antes de llamar a Google', async () => {
    const usuario = userEvent.setup()
    const fetchFalso = simularFetch({})
    render(<AgendarGoogleCalendar candidato={candidato} />)

    await usuario.clear(screen.getByLabelText(/participantes/i))
    await usuario.click(screen.getByRole('button', { name: /crear evento/i }))
    expect(await screen.findByRole('status')).toHaveTextContent('Agrega al menos un participante.')

    await usuario.type(screen.getByLabelText(/participantes/i), 'tomas@correo.cl, no-es-correo')
    await usuario.click(screen.getByRole('button', { name: /crear evento/i }))
    await waitFor(() => expect(screen.getByRole('status')).toHaveTextContent('"no-es-correo" no es válido'))
    expect(fetchFalso).not.toHaveBeenCalled()
  })

  it('muestra el error si Google no está disponible', async () => {
    const usuario = userEvent.setup()
    render(<AgendarGoogleCalendar candidato={candidato} />)

    await usuario.click(screen.getByRole('button', { name: /crear evento/i }))
    expect(await screen.findByRole('status')).toHaveTextContent(/no se cargó google/i)
  })
})
