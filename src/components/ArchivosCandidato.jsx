import { useEffect, useState } from 'react'
import { descargarArchivo, listarArchivos, subirAnotaciones } from '../services/archivosService'
import { leerSesion } from '../services/sesion'
import ArchivoFila from './ArchivoFila'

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
    if (!anotaciones || !autorizado) return

    setError('')
    setAviso('')
    setSubiendo(true)
    try {
      const archivo = await subirAnotaciones(candidatoId, anotaciones, autorizado)
      setArchivos((actuales) => [archivo, ...actuales])
      setAnotaciones(null)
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
          <label className="upload-field">
            <i className="bi bi-file-earmark-arrow-up" />{' '}
            {anotaciones ? anotaciones.name : 'Subir anotaciones (PDF, DOCX o TXT)'}
            <input
              type="file"
              accept=".pdf,.docx,.txt"
              onChange={(evento) => setAnotaciones(evento.target.files?.[0] ?? null)}
              required
            />
          </label>
          <button className="btn btn-outline-secondary btn-sm mt-2" type="submit" disabled={!autorizado || !anotaciones || subiendo}>
            {subiendo ? 'Subiendo...' : 'Guardar anotaciones'}
          </button>
        </form>
      )}
    </div>
  )
}

export default ArchivosCandidato
