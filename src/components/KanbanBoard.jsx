import { useEffect, useState } from 'react'
import { ESTADOS } from '../data/candidatos'
import { listarBitacora } from '../services/candidatosApi'
import { leerSesion } from '../services/sesion'

const COLUMNAS = [
  { titulo: 'Pendiente', estados: [ESTADOS.REVISION] },
  { titulo: 'En proceso', estados: [ESTADOS.APROBADO, ESTADOS.DERIVADO, ESTADOS.AGENDADO] },
  { titulo: 'Finalizada', estados: [ESTADOS.RECHAZADO, ESTADOS.FINALIZADO] },
]

function diasEnEstado(candidato, historial) {
  const estadoApi = candidato.estadoApi
  const cambio = historial.find((registro) =>
    registro.estadoAnterior !== registro.estadoNuevo
      && registro.estadoNuevo === estadoApi,
  )
  const fecha = cambio?.fecha ?? candidato.fechaSolicitud
  if (!fecha) return 0
  return Math.max(0, Math.floor((Date.now() - new Date(fecha).getTime()) / 86400000))
}

function TarjetaKanban({ candidato, evaluadores, historial, alCambiarEstado }) {
  const [responsable, setResponsable] = useState(candidato.responsable ?? '')
  const [guardando, setGuardando] = useState(false)
  const [error, setError] = useState('')

  async function cambiar(estado, cambios = {}) {
    setGuardando(true)
    setError('')
    const actualizado = await alCambiarEstado(candidato.id, { estado, ...cambios })
    if (!actualizado) {
      setError('No se pudo mover la tarjeta. Verifica las reglas de transición e inténtalo nuevamente.')
    }
    setGuardando(false)
  }

  return (
    <article className="card h-100">
      <div className="card-body">
        <h3 className="h6 mb-1">{candidato.nombre}</h3>
        <p className="small text-secondary mb-2">{candidato.cargo}</p>
        <p className="small mb-1">Responsable: {candidato.responsable || 'Sin asignar'}</p>
        <p className="small text-secondary mb-3">{diasEnEstado(candidato, historial)} días en este estado</p>

        {candidato.estado === ESTADOS.REVISION && (
          <div className="d-flex flex-wrap gap-2">
            <button className="btn btn-sm btn-success" type="button" disabled={guardando} onClick={() => cambiar(ESTADOS.APROBADO)}>
              Aprobar
            </button>
            <button className="btn btn-sm btn-outline-danger" type="button" disabled={guardando} onClick={() => cambiar(ESTADOS.RECHAZADO)}>
              Rechazar
            </button>
          </div>
        )}

        {candidato.estado === ESTADOS.APROBADO && (
          <div>
            <label className="form-label small" htmlFor={`evaluador-${candidato.id}`}>Evaluador responsable</label>
            <select
              id={`evaluador-${candidato.id}`}
              className="form-select form-select-sm mb-2"
              value={responsable}
              onChange={(evento) => setResponsable(evento.target.value)}
            >
              <option value="">Selecciona un evaluador</option>
              {evaluadores.map((evaluador) => <option key={evaluador}>{evaluador}</option>)}
            </select>
            <button
              className="btn btn-sm btn-aqua"
              type="button"
              disabled={guardando || !responsable}
              onClick={() => cambiar(ESTADOS.DERIVADO, { responsable })}
            >
              Derivar al evaluador
            </button>
          </div>
        )}

        {error && <p className="small text-danger mt-2 mb-0" role="alert">{error}</p>}
      </div>
    </article>
  )
}

function KanbanBoard({ candidatos, evaluadores, alCambiarEstado }) {
  const [historiales, setHistoriales] = useState({})
  const [error, setError] = useState('')
  const conSesion = Boolean(leerSesion()?.token)

  useEffect(() => {
    if (!conSesion || candidatos.length === 0) return

    let vigente = true
    Promise.all(candidatos.map(async (candidato) => [
      candidato.id,
      await listarBitacora(candidato.id),
    ]))
      .then((resultados) => {
        if (vigente) {
          setHistoriales(Object.fromEntries(resultados))
          setError('')
        }
      })
      .catch((errorApi) => vigente && setError(errorApi.message))

    return () => {
      vigente = false
    }
  }, [candidatos, conSesion])

  return (
    <section className="mb-4" aria-label="Tablero Kanban">
      <p className="tag mb-1">SEGUIMIENTO DEL PROCESO</p>
      <h2 className="h4 mb-3">Tablero Kanban</h2>
      {error && <div className="alert alert-danger" role="alert">No se pudo cargar la bitácora: {error}</div>}
      <div className="row g-3">
        {COLUMNAS.map((columna) => {
          const tarjetas = candidatos.filter((candidato) => columna.estados.includes(candidato.estado))
          return (
            <div className="col-12 col-lg-4" key={columna.titulo}>
              <section className="h-100 rounded border p-3" aria-label={`Columna ${columna.titulo}`}>
                <h3 className="h5">{columna.titulo} <span className="badge text-bg-secondary">{tarjetas.length}</span></h3>
                <div className="d-grid gap-2">
                  {tarjetas.map((candidato) => (
                    <TarjetaKanban
                      key={candidato.id}
                      candidato={candidato}
                      evaluadores={evaluadores}
                      historial={historiales[candidato.id] ?? []}
                      alCambiarEstado={alCambiarEstado}
                    />
                  ))}
                  {tarjetas.length === 0 && <p className="small text-secondary mb-0">No hay candidatos en esta etapa.</p>}
                </div>
              </section>
            </div>
          )
        })}
      </div>
    </section>
  )
}

export default KanbanBoard
