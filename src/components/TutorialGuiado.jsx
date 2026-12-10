import { useState } from 'react'
import { ROLES } from '../data/roles'
import { TUTORIALES } from '../data/tutoriales'
import { leerSesion } from '../services/sesion'

const VERSION_TUTORIAL = '1'

function claveDePersistencia(rol, nombreUsuario) {
  const sesion = leerSesion()
  if (!rol || rol === ROLES.POSTULANTE || !sesion?.token) return ''
  const identidad = sesion.usuario || nombreUsuario || rol
  return `aquafiles:guia:${VERSION_TUTORIAL}:${rol}:${identidad.toLowerCase()}`
}

function TutorialGuiado({ rol, nombreUsuario, forzarAbierto = false, alCerrar = () => {} }) {
  const [clavePersistencia] = useState(() => claveDePersistencia(rol, nombreUsuario))
  const [abiertoPrimeraVisita, setAbiertoPrimeraVisita] = useState(() => {
    const clave = claveDePersistencia(rol, nombreUsuario)
    return Boolean(clave) && localStorage.getItem(clave) !== VERSION_TUTORIAL
  })
  const [pasoActual, setPasoActual] = useState(0)
  const pasos = TUTORIALES[rol] ?? []
  const paso = pasos[pasoActual]

  function cerrar() {
    if (clavePersistencia) localStorage.setItem(clavePersistencia, VERSION_TUTORIAL)
    setAbiertoPrimeraVisita(false)
    setPasoActual(0)
    alCerrar()
  }

  if (!(abiertoPrimeraVisita || forzarAbierto) || !paso) return null

  return (
    <div className="tutorial-backdrop">
      <section
        className="tutorial-card"
        role="dialog"
        aria-modal="true"
        aria-labelledby="tutorial-titulo"
        aria-describedby="tutorial-descripcion"
      >
        <p className="tag mb-1">Guía de AquaFiles · {pasoActual + 1} de {pasos.length}</p>
        <h2 id="tutorial-titulo">{paso.titulo}</h2>
        <p id="tutorial-descripcion">{paso.descripcion}</p>
        <div className="tutorial-actions">
          <button className="btn btn-outline-secondary" type="button" onClick={cerrar}>
            Cerrar tutorial
          </button>
          <div>
            <button
              className="btn btn-outline-primary me-2"
              type="button"
              disabled={pasoActual === 0}
              onClick={() => setPasoActual((actual) => actual - 1)}
            >
              Anterior
            </button>
            {pasoActual < pasos.length - 1 ? (
              <button
                className="btn btn-aqua"
                type="button"
                onClick={() => setPasoActual((actual) => actual + 1)}
              >
                Siguiente
              </button>
            ) : (
              <button className="btn btn-aqua" type="button" onClick={cerrar}>
                Finalizar
              </button>
            )}
          </div>
        </div>
      </section>
    </div>
  )
}

export default TutorialGuiado
