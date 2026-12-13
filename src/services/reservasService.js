import { pedir } from './api'

// Reservas de entrevista guardadas en AquaFiles (id del evento de Google, fecha, invitados y Meet).

export async function buscarReserva(candidatoId) {
  const reservas = await pedir(`/reservas?candidatoId=${candidatoId}`)
  return reservas?.[0] ?? null
}

export function crearReserva(datos) {
  return pedir('/reservas', { metodo: 'POST', cuerpo: datos })
}

export function reprogramarReserva(id, datos) {
  return pedir(`/reservas/${id}`, { metodo: 'PUT', cuerpo: datos })
}
