import { useEffect, useState } from 'react'
import { listarBitacora } from '../services/candidatosApi'
import { leerSesion } from '../services/sesion'

const ACCIONES = {
  CAMBIO_ESTADO: 'Cambio de estado',
  DERIVACION: 'Derivación',
  OBSERVACION: 'Observación',
}

function BitacoraCandidato({ candidatoId }) {
  const conSesion = Boolean(leerSesion()?.token)
  const [registros, setRegistros] = useState([])
  const [cargando, setCargando] = useState(conSesion)
  const [error, setError] = useState('')

  useEffect(() => {
    if (!conSesion) return

    let vigente = true
    listarBitacora(candidatoId)
      .then((datos) => vigente && setRegistros(datos))
      .catch((errorApi) => vigente && setError(errorApi.message))
      .finally(() => vigente && setCargando(false))
    return () => {
      vigente = false
    }
  }, [candidatoId, conSesion])

  if (cargando) return <p role="status">Cargando bitácora...</p>
  if (error) return <div className="alert alert-danger" role="alert">{error}</div>
  if (!conSesion) return <p>Inicia sesión con una cuenta interna para consultar el historial.</p>
  if (registros.length === 0) return <p>Este candidato aún no tiene acciones registradas.</p>

  return (
    <ol className="list-group list-group-numbered">
      {registros.map((registro) => (
        <li className="list-group-item" key={registro.id}>
          <strong>{ACCIONES[registro.accion] ?? registro.accion}</strong>
          <div>
            {registro.accion === 'OBSERVACION'
              ? registro.comentario
              : registro.estadoAnterior && registro.estadoNuevo
                ? `${registro.estadoAnterior} → ${registro.estadoNuevo}`
                : registro.comentario}
          </div>
          {registro.accion === 'DERIVACION' && registro.comentario && <div>{registro.comentario}</div>}
          <small className="text-secondary">
            {registro.usuarioResponsable} · {new Date(registro.fecha).toLocaleString()}
          </small>
        </li>
      ))}
    </ol>
  )
}

export default BitacoraCandidato
