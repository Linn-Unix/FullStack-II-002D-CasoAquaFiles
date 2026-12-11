import { useEffect, useState } from 'react'
import Encabezado from '../components/Encabezado'
import IndicadorCard from '../components/IndicadorCard'
import { obtenerPanelJefatura } from '../services/dashboardService'

const ETAPAS = ['Pendiente', 'En proceso', 'Finalizada']
const FILTROS_VACIOS = { responsable: '', etapa: '', desde: '', hasta: '' }

// Barra horizontal simple: el ancho es proporcional al valor y el número siempre se muestra en texto.
function Barra({ etiqueta, valor, maximo, variante = '' }) {
  const ancho = maximo > 0 ? Math.round((valor / maximo) * 100) : 0
  return (
    <div className="barra-fila">
      <span className="barra-etiqueta">{etiqueta}</span>
      <div className="barra-pista" aria-hidden="true">
        <div className={`barra-relleno ${variante}`} style={{ width: `${ancho}%` }} />
      </div>
      <strong className="barra-valor">{valor}</strong>
    </div>
  )
}

// Panel de jefatura: solo consulta. No tiene botones para modificar candidatos ni evaluaciones.
function JefaturaPage({ modoOscuro, alCambiarTema }) {
  const [filtros, setFiltros] = useState(FILTROS_VACIOS)
  const [panel, setPanel] = useState(null)
  const [cargando, setCargando] = useState(true)
  const [error, setError] = useState('')

  // 1. Cada vez que cambia un filtro se vuelve a pedir el panel al backend.
  useEffect(() => {
    let vigente = true
    obtenerPanelJefatura(filtros)
      .then((datos) => {
        if (!vigente) return
        setPanel(datos)
        setError('')
      })
      .catch((errorApi) => vigente && setError(errorApi.message))
      .finally(() => vigente && setCargando(false))
    return () => {
      vigente = false
    }
  }, [filtros])

  function cambiarFiltro(evento) {
    const { name, value } = evento.target
    setFiltros((actuales) => ({ ...actuales, [name]: value }))
  }

  const indicadores = panel
    ? [
        { id: 1, valor: panel.postulaciones, titulo: 'Postulaciones' },
        { id: 2, valor: panel.pendientes, titulo: 'Pendientes' },
        { id: 3, valor: panel.enProceso, titulo: 'En proceso' },
        { id: 4, valor: panel.entrevistasAgendadas, titulo: 'Entrevistas agendadas' },
        { id: 5, valor: panel.finalizadas, titulo: 'Finalizadas' },
        { id: 6, valor: panel.atrasados.length, titulo: 'Casos atrasados' },
      ]
    : []
  const maximoEtapa = panel ? Math.max(panel.pendientes, panel.enProceso, panel.finalizadas) : 0
  const maximoCarga = panel ? Math.max(0, ...panel.porResponsable.map((fila) => fila.asignados)) : 0

  return (
    <main className="container py-4">
      <Encabezado
        titulo="Panel de jefatura"
        subtitulo="Seguimiento de solicitudes, carga de trabajo y plazos del proceso psicolaboral."
        modoOscuro={modoOscuro}
        alCambiarTema={alCambiarTema}
      />

      <div className="alert alert-info d-flex gap-2 align-items-center" role="note">
        <i className="bi bi-eye" aria-hidden="true" />
        <span>Vista de <strong>solo consulta</strong>: la jefatura no puede modificar candidatos ni evaluaciones.</span>
      </div>

      {/* 2. Filtros */}
      <form className="panel p-3 mb-4" aria-label="Filtros del panel" onSubmit={(evento) => evento.preventDefault()}>
        <div className="row g-3 align-items-end">
          <div className="col-md-3">
            <label className="form-label" htmlFor="filtro-responsable">Responsable</label>
            <select id="filtro-responsable" name="responsable" className="form-select" value={filtros.responsable} onChange={cambiarFiltro}>
              <option value="">Todos</option>
              {(panel?.responsables ?? []).map((nombre) => (
                <option key={nombre} value={nombre}>{nombre}</option>
              ))}
            </select>
          </div>
          <div className="col-md-3">
            <label className="form-label" htmlFor="filtro-etapa">Etapa</label>
            <select id="filtro-etapa" name="etapa" className="form-select" value={filtros.etapa} onChange={cambiarFiltro}>
              <option value="">Todas</option>
              {ETAPAS.map((etapa) => (
                <option key={etapa} value={etapa}>{etapa}</option>
              ))}
            </select>
          </div>
          <div className="col-6 col-md-2">
            <label className="form-label" htmlFor="filtro-desde">Desde</label>
            <input id="filtro-desde" name="desde" type="date" className="form-control" value={filtros.desde} onChange={cambiarFiltro} />
          </div>
          <div className="col-6 col-md-2">
            <label className="form-label" htmlFor="filtro-hasta">Hasta</label>
            <input id="filtro-hasta" name="hasta" type="date" className="form-control" value={filtros.hasta} onChange={cambiarFiltro} />
          </div>
          <div className="col-md-2">
            <button type="button" className="btn btn-outline-secondary w-100" onClick={() => setFiltros(FILTROS_VACIOS)}>
              Limpiar filtros
            </button>
          </div>
        </div>
      </form>

      {cargando && <div className="alert alert-info" role="status">Cargando indicadores...</div>}
      {error && <div className="alert alert-danger" role="alert">{error}</div>}

      {panel && (
        <>
          {/* 3. Indicadores principales */}
          <section className="row g-3 mb-4" aria-label="Indicadores">
            {indicadores.map((indicador) => (
              <IndicadorCard key={indicador.id} valor={indicador.valor} titulo={indicador.titulo} />
            ))}
          </section>

          {/* 4. Gráficos de barras */}
          <div className="row g-4 mb-4">
            <div className="col-md-6">
              <section className="panel p-3 h-100" aria-labelledby="grafico-etapas">
                <h2 id="grafico-etapas" className="h5">Solicitudes por etapa</h2>
                <Barra etiqueta="Pendiente" valor={panel.pendientes} maximo={maximoEtapa} variante="pendiente" />
                <Barra etiqueta="En proceso" valor={panel.enProceso} maximo={maximoEtapa} variante="en-proceso" />
                <Barra etiqueta="Finalizada" valor={panel.finalizadas} maximo={maximoEtapa} variante="finalizada" />
              </section>
            </div>
            <div className="col-md-6">
              <section className="panel p-3 h-100" aria-labelledby="grafico-carga">
                <h2 id="grafico-carga" className="h5">Carga de trabajo por responsable</h2>
                {panel.porResponsable.length === 0 && <p className="text-muted mb-0">Sin solicitudes para estos filtros.</p>}
                {panel.porResponsable.map((fila) => (
                  <Barra key={fila.responsable} etiqueta={fila.responsable} valor={fila.asignados} maximo={maximoCarga} />
                ))}
              </section>
            </div>
          </div>

          {/* 5. Detalle por responsable */}
          <section className="panel mb-4" aria-labelledby="tabla-responsables">
            <h2 id="tabla-responsables" className="h5 p-3 mb-0">Seguimiento por responsable</h2>
            <div className="table-responsive">
              <table className="table align-middle mb-0">
                <thead>
                  <tr><th>Responsable</th><th>Asignados</th><th>En proceso</th><th>Finalizados</th><th>Atrasados</th></tr>
                </thead>
                <tbody>
                  {panel.porResponsable.map((fila) => (
                    <tr key={fila.responsable}>
                      <td>{fila.responsable}</td>
                      <td>{fila.asignados}</td>
                      <td>{fila.enProceso}</td>
                      <td>{fila.finalizados}</td>
                      <td>{fila.atrasados > 0 ? <span className="badge text-bg-danger">{fila.atrasados} atrasado(s)</span> : 'Al día'}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </section>

          {/* 6. Casos atrasados */}
          <section className="panel" aria-labelledby="tabla-atrasados">
            <h2 id="tabla-atrasados" className="h5 p-3 mb-0">
              Casos atrasados <small className="text-muted">(más de {panel.plazoDias} días en la misma etapa)</small>
            </h2>
            {panel.atrasados.length === 0 ? (
              <p className="px-3 pb-3 mb-0">No hay casos atrasados. 👍</p>
            ) : (
              <div className="table-responsive">
                <table className="table align-middle mb-0">
                  <thead>
                    <tr><th>Candidato</th><th>Cargo</th><th>Responsable</th><th>Etapa</th><th>Días en la etapa</th></tr>
                  </thead>
                  <tbody>
                    {panel.atrasados.map((caso) => (
                      <tr key={caso.id ?? caso.nombre}>
                        <td>{caso.nombre}</td>
                        <td>{caso.cargo}</td>
                        <td>{caso.responsable}</td>
                        <td>{caso.etapa}</td>
                        <td><strong>{caso.diasEnEtapa}</strong></td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </section>
        </>
      )}
    </main>
  )
}

export default JefaturaPage
