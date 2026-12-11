import { pedir } from './api'

export function obtenerNotificaciones() {
  return pedir('/notificaciones')
}
