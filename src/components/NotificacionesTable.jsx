import { useEffect, useState } from 'react'
import { obtenerNotificaciones } from '../services/notificacionesService'

const EVENTOS = {
  POSTULACION_RECIBIDA: 'Postulación recibida',
  NUEVA_POSTULACION_ANALISTA: 'Nueva postulación',
  EVALUADOR_ASIGNADO: 'Evaluador asignado',
  ENTREVISTA_AGENDADA: 'Entrevista agendada',
  ENTREVISTA_REPROGRAMADA: 'Entrevista reprogramada',
  PROCESO_CERRADO: 'Proceso cerrado',
  POSTULACION_RECHAZADA: 'Postulación no seleccionada',
  AVANCE_PROCESO: 'Avance a entrevista',
}

function NotificacionesTable() {
  const [notificaciones, setNotificaciones] = useState([])
  const [cargando, setCargando] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    obtenerNotificaciones()
      .then(setNotificaciones)
      .catch((errorApi) => setError(errorApi.message))
      .finally(() => setCargando(false))
  }, [])

  return (
    <section className="panel p-3 mb-4" aria-labelledby="notificaciones-titulo">
      <h2 id="notificaciones-titulo" className="h5">Historial de notificaciones</h2>
      {cargando && <p role="status">Cargando notificaciones...</p>}
      {error && <div className="alert alert-danger" role="alert">{error}</div>}
      {!cargando && !error && notificaciones.length === 0 && (
        <p className="mb-0">Todavía no hay notificaciones registradas.</p>
      )}
      {!cargando && !error && notificaciones.length > 0 && (
        <div className="table-responsive">
          <table className="table table-hover align-middle mb-0">
            <thead>
              <tr>
                <th>Fecha</th>
                <th>Destinatario</th>
                <th>Evento</th>
                <th>Estado</th>
                <th>Detalle</th>
              </tr>
            </thead>
            <tbody>
              {notificaciones.map((notificacion) => (
                <tr key={notificacion.id}>
                  <td>{new Date(notificacion.fechaCreacion).toLocaleString('es-CL')}</td>
                  <td>{notificacion.destinatario}</td>
                  <td>{EVENTOS[notificacion.evento] ?? notificacion.evento}</td>
                  <td>
                    <span className={`badge ${notificacion.estado === 'ENVIADO' ? 'text-bg-success' : 'text-bg-danger'}`}>
                      {notificacion.estado === 'ENVIADO' ? 'Enviado' : 'Error'}
                    </span>
                  </td>
                  <td>{notificacion.error || notificacion.idResend || '—'}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </section>
  )
}

export default NotificacionesTable
