import { useEffect, useState } from 'react'
import { crearEventoEntrevista, googleConfigurado, reprogramarEventoEntrevista } from '../services/googleCalendar'
import { buscarReserva, crearReserva, reprogramarReserva } from '../services/reservasService'
import { leerSesion } from '../services/sesion'
import { formatearFecha } from '../utils/candidatos'

const DURACION = 30
const CORREO = /^[^\s@]+@[^\s@]+\.[^\s@]+$/
const NOMBRE_ESTADO = { AGENDADA: 'Agendada', REPROGRAMADA: 'Reprogramada' }

// Ayudas: separa los correos escritos con coma y agrega los segundos que espera el backend.
function separarCorreos(texto) {
  return texto.split(',').map((correo) => correo.trim()).filter(Boolean)
}

function aFechaBackend(valor) {
  return valor.length === 16 ? `${valor}:00` : valor
}

// Reserva de la entrevista en Google Calendar con enlace de Meet.
// La reserva queda guardada en AquaFiles: se puede consultar y reprogramar sin perder el evento.
// "alCambiarFecha" avisa a la ficha cuando la entrevista queda en otro día, para mantener la fecha sincronizada.
function AgendarGoogleCalendar({ candidato, alCambiarFecha }) {
  const candidatoId = candidato.candidatoId ?? candidato.id
  const conSesion = Boolean(leerSesion()?.token)

  // 1. La hora parte a las 10:00 del día agendado; el evaluador puede cambiarla.
  const [inicio, setInicio] = useState(`${candidato.fechaEntrevista}T10:00`)
  const [participantes, setParticipantes] = useState(candidato.correo ?? '')
  const [reserva, setReserva] = useState(null)
  const [evento, setEvento] = useState(null)
  const [mensaje, setMensaje] = useState('')
  const [ocupado, setOcupado] = useState(false)

  // 2. Si hay sesión, se busca la reserva guardada para mostrarla y poder reprogramarla.
  useEffect(() => {
    if (!conSesion || !candidatoId) return
    let vigente = true
    buscarReserva(candidatoId)
      .then((guardada) => {
        if (!vigente || !guardada) return
        setReserva(guardada)
        setInicio(guardada.inicio.slice(0, 16))
        setParticipantes(guardada.participantes.join(', '))
      })
      .catch(() => {
        // Si no se puede consultar, el evaluador igual puede crear el evento.
      })
    return () => {
      vigente = false
    }
  }, [conSesion, candidatoId])

  function validarParticipantes() {
    const lista = separarCorreos(participantes)
    if (lista.length === 0) throw new Error('Agrega al menos un participante.')
    const invalido = lista.find((correo) => !CORREO.test(correo))
    if (invalido) throw new Error(`El correo "${invalido}" no es válido.`)
    return lista
  }

  function avisarCambioDeFecha() {
    const dia = inicio.slice(0, 10)
    if (dia !== candidato.fechaEntrevista) alCambiarFecha?.(dia)
  }

  async function crear() {
    setOcupado(true)
    setMensaje('')
    try {
      const lista = validarParticipantes()
      const creado = await crearEventoEntrevista({
        nombre: candidato.nombre,
        cargo: candidato.cargo,
        participantes: lista,
        inicio: new Date(inicio),
        duracion: DURACION,
      })
      setEvento(creado)
      if (!conSesion) {
        setMensaje('Entrevista creada en Google Calendar.')
        return
      }
      try {
        const guardada = await crearReserva({
          candidatoId,
          eventoId: creado.id,
          inicio: aFechaBackend(inicio),
          duracionMinutos: DURACION,
          participantes: lista,
          urlMeet: creado.hangoutLink ?? '',
          urlEvento: creado.htmlLink ?? '',
        })
        setReserva(guardada)
        setMensaje('Entrevista creada en Google Calendar y guardada en AquaFiles.')
        avisarCambioDeFecha()
      } catch (errorApi) {
        setMensaje(`El evento se creó en Google Calendar, pero no se pudo guardar en AquaFiles: ${errorApi.message}`)
      }
    } catch (error) {
      setMensaje(error.message)
    } finally {
      setOcupado(false)
    }
  }

  async function reprogramar() {
    setOcupado(true)
    setMensaje('')
    try {
      const lista = validarParticipantes()
      const actualizado = await reprogramarEventoEntrevista(reserva.eventoId, {
        inicio: new Date(inicio),
        participantes: lista,
        duracion: reserva.duracionMinutos,
      })
      const guardada = await reprogramarReserva(reserva.id, {
        inicio: aFechaBackend(inicio),
        participantes: lista,
        urlMeet: actualizado.hangoutLink ?? '',
      })
      setReserva(guardada)
      setMensaje('Entrevista reprogramada. Google avisó a los participantes.')
      avisarCambioDeFecha()
    } catch (error) {
      setMensaje(error.message)
    } finally {
      setOcupado(false)
    }
  }

  const urlMeet = reserva?.urlMeet ?? evento?.hangoutLink
  const urlEvento = reserva?.urlEvento ?? evento?.htmlLink

  return (
    <div className="stage-note">
      <strong className="d-block mb-2"><i className="bi bi-google" /> Google Calendar y Meet</strong>

      {/* 3. Reserva guardada en AquaFiles */}
      {reserva && (
        <div className="small mb-2" aria-label="Reserva guardada">
          <span className="badge text-bg-success me-1">{NOMBRE_ESTADO[reserva.estado] ?? reserva.estado}</span>
          {formatearFecha(reserva.inicio.slice(0, 10))} a las {reserva.inicio.slice(11, 16)} · {reserva.duracionMinutos} min
          <span className="d-block">Invitados: {reserva.participantes.join(', ')}</span>
        </div>
      )}

      {!googleConfigurado() ? (
        <p className="small mb-0">
          <i className="bi bi-calendar-x" /> Google Calendar no está configurado (falta VITE_GOOGLE_CLIENT_ID).
        </p>
      ) : (
        <>
          <label className="form-label small fw-bold w-100">
            Fecha y hora de la entrevista
            <input className="form-control" type="datetime-local" value={inicio} onChange={(evento) => setInicio(evento.target.value)} />
          </label>
          <label className="form-label small fw-bold w-100">
            Participantes (correos separados por coma)
            <input className="form-control" type="text" value={participantes} onChange={(evento) => setParticipantes(evento.target.value)} />
          </label>
          {reserva ? (
            <button className="btn btn-outline-primary btn-sm" type="button" onClick={reprogramar} disabled={ocupado}>
              {ocupado ? 'Reprogramando...' : 'Reprogramar entrevista'}
            </button>
          ) : (
            <button className="btn btn-outline-primary btn-sm" type="button" onClick={crear} disabled={ocupado}>
              {ocupado ? 'Creando...' : 'Crear evento con Google Meet'}
            </button>
          )}
          <small className="d-block mt-1">Google enviará la invitación a los participantes.</small>
        </>
      )}

      {mensaje && <p className="small mt-2 mb-1" role="status">{mensaje}</p>}
      {/* 4. Renderizado condicional: los enlaces solo aparecen si hay un evento. */}
      {(urlEvento || urlMeet) && (
        <div className="small">
          {urlEvento && <a href={urlEvento} target="_blank" rel="noreferrer">Ver en Google Calendar</a>}
          {urlEvento && urlMeet && ' · '}
          {urlMeet && <a href={urlMeet} target="_blank" rel="noreferrer">Entrar a Google Meet</a>}
        </div>
      )}
    </div>
  )
}

export default AgendarGoogleCalendar
