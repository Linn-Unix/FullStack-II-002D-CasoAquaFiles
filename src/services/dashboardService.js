import { pedir } from './api'

export function obtenerResumen() {
  return pedir('/dashboard/resumen')
}

// Panel de jefatura. Solo se envían los filtros que tienen valor.
export function obtenerPanelJefatura(filtros = {}) {
  const parametros = new URLSearchParams()
  Object.entries(filtros).forEach(([clave, valor]) => {
    if (valor) parametros.append(clave, valor)
  })
  const consulta = parametros.toString()
  return pedir(`/dashboard/jefatura${consulta ? `?${consulta}` : ''}`)
}