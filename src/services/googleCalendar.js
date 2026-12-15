// Integración con Google Calendar (basada en el ejemplo "aqua-calendar" del profesor).
// Crea la entrevista en el calendario del evaluador, con enlace de Google Meet e invitación al candidato.

const URL_BASE = 'https://www.googleapis.com/calendar/v3/calendars/primary/events'
const URL_EVENTOS = `${URL_BASE}?conferenceDataVersion=1&sendUpdates=all`
const PERMISO = 'https://www.googleapis.com/auth/calendar.events'
const DURACION_MINUTOS = 30

export function googleConfigurado() {
  return Boolean(import.meta.env.VITE_GOOGLE_CLIENT_ID)
}

// 1. Pide a Google un token de acceso. Google muestra su propia ventana de permiso.
function solicitarToken() {
  return new Promise((resolver, rechazar) => {
    if (!window.google?.accounts?.oauth2) {
      rechazar(new Error('No se cargó Google. Revisa tu conexión e inténtalo de nuevo.'))
      return
    }
    window.google.accounts.oauth2
      .initTokenClient({
        client_id: import.meta.env.VITE_GOOGLE_CLIENT_ID,
        scope: PERMISO,
        callback: ({ access_token: token }) => (token ? resolver(token) : rechazar(new Error('Acceso denegado.'))),
        error_callback: () => rechazar(new Error('Autorización cancelada.')),
      })
      .requestAccessToken()
  })
}

// 2. Arma el evento: 30 minutos (o la duración indicada), con Google Meet y los participantes como invitados.
//    "participantes" es una lista de correos; si no viene, se invita solo al candidato ("correo").
function invitados({ participantes, correo }) {
  const lista = participantes ?? (correo ? [correo] : [])
  return lista.map((email) => ({ email }))
}

function fechaFin(inicio, duracion = DURACION_MINUTOS) {
  return new Date(inicio.getTime() + duracion * 60 * 1000)
}

export function armarEvento({ nombre, correo, participantes, cargo, inicio, duracion }) {
  return {
    summary: `Entrevista psicolaboral - ${nombre}`,
    description: `Entrevista para el cargo ${cargo} (AquaChile).`,
    start: { dateTime: inicio.toISOString() },
    end: { dateTime: fechaFin(inicio, duracion).toISOString() },
    attendees: invitados({ participantes, correo }),
    conferenceData: {
      createRequest: {
        requestId: crypto.randomUUID(),
        conferenceSolutionKey: { type: 'hangoutsMeet' },
      },
    },
  }
}

function validarFecha(inicio) {
  if (Number.isNaN(inicio.getTime()) || inicio <= new Date()) {
    throw new Error('Selecciona una fecha y hora futura.')
  }
}

async function enviarAGoogle(url, metodo, cuerpo, mensajeError) {
  const token = await solicitarToken()
  const respuesta = await fetch(url, {
    method: metodo,
    headers: { Authorization: `Bearer ${token}`, 'Content-Type': 'application/json' },
    body: JSON.stringify(cuerpo),
  })
  const evento = await respuesta.json()
  if (!respuesta.ok) throw new Error(evento.error?.message || mensajeError)
  return evento
}

// 3. Valida la fecha, pide permiso y crea el evento. Devuelve el evento creado por Google.
export async function crearEventoEntrevista(datos) {
  validarFecha(datos.inicio)
  return enviarAGoogle(URL_EVENTOS, 'POST', armarEvento(datos), 'No se pudo crear el evento en Google Calendar.')
}

// 4. Reprograma un evento existente: cambia la hora (y los invitados) y Google avisa a todos los participantes.
export async function reprogramarEventoEntrevista(eventoId, { inicio, participantes, duracion }) {
  validarFecha(inicio)
  const url = `${URL_BASE}/${encodeURIComponent(eventoId)}?sendUpdates=all`
  const cambios = {
    start: { dateTime: inicio.toISOString() },
    end: { dateTime: fechaFin(inicio, duracion).toISOString() },
  }
  if (participantes?.length) cambios.attendees = invitados({ participantes })
  return enviarAGoogle(url, 'PATCH', cambios, 'No se pudo reprogramar el evento en Google Calendar.')
}
