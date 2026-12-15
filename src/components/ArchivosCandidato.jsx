import { useEffect, useState } from 'react'
import { descargarArchivo, listarArchivos, subirAnotaciones } from '../services/archivosService'
import { leerSesion } from '../services/sesion'
import ArchivoFila from './ArchivoFila'

// Borrador de las notas que el evaluador escribe durante la entrevista. Se guarda en el navegador
// para no perderlo si la página se recarga; al guardar en la carpeta del candidato se borra.
const claveBorrador = (candidatoId) => `aquafiles-notas-entrevista-${candidatoId}`

function leerBorrador(candidatoId) {
  try {
    return localStorage.getItem(claveBorrador(candidatoId)) ?? ''
  } catch {
    return ''
  }
}

function escribirBorrador(candidatoId, texto) {
  try {
    if (texto) localStorage.setItem(claveBorrador(candidatoId), texto)
    else localStorage.removeItem(claveBorrador(candidatoId))
  } catch {
    // Sin almacenamiento del navegador las notas siguen en pantalla hasta guardarlas.
  }
}

// Las notas escritas en vivo se guardan como un archivo .txt con la fecha y hora de la entrevista.
export function notasComoArchivo(texto, fecha = new Date()) {
  const marca = fecha.toISOString().slice(0, 16).replace('T', '_').replace(':', '-')
  return new File([texto], `notas-entrevista-${marca}.txt`, { type: 'text/plain' })
}

// Archivos privados de un candidato, con la carpeta donde quedaron y un botón para descargarlos.
// Sin sesión (modo demostración) solo muestra el nombre del CV.
function ArchivosCandidato({ candidatoId, nombreCv, permitirSubirAnotaciones = false }) {
  const conSesion = Boolean(leerSesion()?.token) && Number.isInteger(candidatoId)
  const [archivos, setArchivos] = useState([])
  const [error, setError] = useState('')
  const [aviso, setAviso] = useState('')
  const [autorizado, setAutorizado] = useState(false)
  const [anotaciones, setAnotaciones] = useState(null)
  const [subiendo, setSubiendo] = useState(false)
  const [notas, setNotas] = useState(() => leerBorrador(candidatoId))

  useEffect(() => {
    if (!conSesion) return
    let vigente = true
    listarArchivos(candidatoId)
      .then((datos) => vigente && setArchivos(datos))
      .catch((errorApi) => vigente && setError(errorApi.message))
    return () => {
      vigente = false
    }
  }, [candidatoId, conSesion])

  async function descargar(archivo) {
    setError('')
    try {
      await descargarArchivo(archivo)
    } catch (errorApi) {
      setError(errorApi.message)
    }
  }

  async function guardarAnotaciones(evento) {
    evento.preventDefault()
    const textoNotas = notas.trim()
    const archivoAEnviar = anotaciones ?? (textoNotas ? notasComoArchivo(textoNotas) : null)
    if (!archivoAEnviar || !autorizado) return

    setError('')
    setAviso('')
    setSubiendo(true)
    try {
      const archivo = await subirAnotaciones(candidatoId, archivoAEnviar, autorizado)
      setArchivos((actuales) => [archivo, ...actuales])
      if (anotaciones) {
        setAnotaciones(null)
      } else {
        setNotas('')
        escribirBorrador(candidatoId, '')
      }
      setAviso('Anotaciones guardadas en la carpeta del candidato.')
    } catch (errorApi) {
      setError(errorApi.message)
    } finally {
      setSubiendo(false)
    }
  }

  if (!conSesion) {
    return <ArchivoFila nombre={nombreCv || 'Sin CV adjunto'} icono="bi-file-earmark-pdf" />
  }

  return (
    <div>
      {error && <small className="d-block text-danger mb-2">{error}</small>}
      {aviso && <small className="d-block text-success mb-2" role="status">{aviso}</small>}
      {archivos.length === 0 && !error && <ArchivoFila nombre={nombreCv || 'Sin CV adjunto'} icono="bi-file-earmark-pdf" />}
      {archivos.map((archivo) => (
        <div key={archivo.id} className="private-file justify-content-between">
          <div className="d-flex gap-2">
            <i className={`bi ${archivo.categoria === 'CV' ? 'bi-file-earmark-pdf' : 'bi-file-earmark-text'}`} />
            <div>
              <strong>{archivo.nombreOriginal}</strong>
              <small>
                {archivo.categoria === 'INFORME'
                  ? 'Informe psicolaboral'
                  : archivo.categoria === 'ANOTACIONES'
                    ? 'Anotaciones de entrevista'
                    : 'CV'}
                {archivo.carpeta ? ` · Carpeta ${archivo.carpeta}` : ''}
                {archivo.categoria === 'ANOTACIONES' && archivo.autorizacionRegistrada
                  ? ' · Autorización registrada'
                  : ''}
              </small>
            </div>
          </div>
          <button className="btn btn-sm btn-outline-secondary" type="button" onClick={() => descargar(archivo)}>
            <i className="bi bi-download" /> Descargar <span className="visually-hidden">{archivo.nombreOriginal}</span>
          </button>
        </div>
      ))}
      {permitirSubirAnotaciones && conSesion && (
        <form className="mt-3" onSubmit={guardarAnotaciones}>
          <label className="form-check mb-2">
            <input
              className="form-check-input"
              type="checkbox"
              checked={autorizado}
              onChange={(evento) => setAutorizado(evento.target.checked)}
              required
            />
            <span className="form-check-label">Confirmo que el candidato autorizó registrar la transcripción de la entrevista.</span>
          </label>
          <label className="form-label small fw-semibold mb-1" htmlFor={`notas-entrevista-${candidatoId}`}>
            Notas durante la entrevista
          </label>
          <textarea
            id={`notas-entrevista-${candidatoId}`}
            className="form-control form-control-sm mb-1"
            rows={5}
            maxLength={20000}
            placeholder="Escribe aquí mientras entrevistas. El borrador se conserva aunque recargues la página."
            value={notas}
            disabled={Boolean(anotaciones)}
            onChange={(evento) => {
              setNotas(evento.target.value)
              escribirBorrador(candidatoId, evento.target.value)
            }}
          />
          <small className="d-block text-muted mb-2">
            Al guardar, las notas quedan como archivo .txt en la carpeta privada del candidato. También puedes subir un archivo:
          </small>
          <label className="upload-field">
            <i className="bi bi-file-earmark-arrow-up" />{' '}
            {anotaciones ? anotaciones.name : 'Subir anotaciones (PDF, DOCX o TXT)'}
            <input
              type="file"
              accept=".pdf,.docx,.txt"
              onChange={(evento) => setAnotaciones(evento.target.files?.[0] ?? null)}
            />
          </label>
          <button
            className="btn btn-outline-secondary btn-sm mt-2"
            type="submit"
            disabled={!autorizado || (!anotaciones && !notas.trim()) || subiendo}
          >
            {subiendo ? 'Subiendo...' : 'Guardar anotaciones'}
          </button>
        </form>
      )}
    </div>
  )
}

export default ArchivosCandidato
