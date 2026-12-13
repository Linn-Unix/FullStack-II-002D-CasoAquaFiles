import { Link, NavLink, useNavigate } from 'react-router-dom'
import { NOMBRES_ROL, ROLES } from '../data/roles'
import logoAquaChile from '../assets/aquachile-logo.png'

// 1. Enlaces del menú. Cada enlace indica qué rol lo puede ver.
const enlaces = [
  { ruta: '/postulacion', texto: 'Mi postulación', rol: ROLES.POSTULANTE },
  { ruta: '/supervisor', texto: 'Reclutamiento', rol: ROLES.SUPERVISOR },
  { ruta: '/ofertas', texto: 'Ofertas', rol: ROLES.SUPERVISOR },
  { ruta: '/dashboard', texto: 'Dashboard', rol: ROLES.SUPERVISOR },
  { ruta: '/psicologo', texto: 'Evaluaciones', rol: ROLES.PSICOLOGO },
  { ruta: '/jefatura', texto: 'Panel de jefatura', rol: ROLES.JEFATURA },
]

// Navegación principal. Recibe por props el rol, el nombre del usuario y la función para salir.
function AppNavbar({ rol, nombreUsuario, alCerrarSesion, alVerTutorial }) {
  const navegar = useNavigate()

  // 2. filter() deja solo el enlace que corresponde al rol actual.
  //    Mientras nadie del personal inicie sesión, se muestra el menú del postulante ("Mi postulación").
  const rolDelMenu = rol ?? ROLES.POSTULANTE
  const enlacesVisibles = enlaces.filter((enlace) => enlace.rol === rolDelMenu)

  // El postulante no inicia sesión (no tiene cuenta): solo el personal interno ve su nombre, su rol y "Cerrar sesión".
  const conSesion = Boolean(rol) && rol !== ROLES.POSTULANTE

  // 3. Al salir borramos la sesión en App y volvemos al inicio.
  function cerrarSesion() {
    alCerrarSesion()
    navegar('/')
  }

  return (
    <nav className="navbar navbar-expand-lg navbar-aqua" data-bs-theme="dark">
      <div className="container">
        <Link className="navbar-brand" to="/">
          <span>AquaFiles</span>
          <span className="navbar-brand-divider" aria-hidden="true" />
          <img className="navbar-brand-logo" src={logoAquaChile} alt="Logo de AquaChile" />
        </Link>

        {/* 4. Este botón aparece cuando la pantalla es pequeña y abre/cierra el menú. */}
        <button
          className="navbar-toggler"
          type="button"
          data-bs-toggle="collapse"
          data-bs-target="#menuPrincipal"
          aria-controls="menuPrincipal"
          aria-expanded="false"
          aria-label="Abrir menú"
        >
          <span className="navbar-toggler-icon"></span>
        </button>

        <div className="collapse navbar-collapse" id="menuPrincipal">
          <div className="navbar-nav ms-auto align-items-lg-center">
            <NavLink to="/" end className="nav-link">Inicio</NavLink>
            {/* El portal de empleos es público; el personal interno no lo necesita en su menú. */}
            {(!rol || rol === ROLES.POSTULANTE) && <NavLink to="/empleos" className="nav-link">Empleos</NavLink>}

            {/* 5. NavLink marca con la clase "active" el enlace de la página actual. */}
            {enlacesVisibles.map((enlace) => (
              <NavLink key={enlace.ruta} to={enlace.ruta} end className="nav-link">
                {enlace.texto}
              </NavLink>
            ))}

            {/* 6. Renderizado condicional: solo mostramos el usuario y "Cerrar sesión" al analista y al evaluador. */}
            {conSesion && (
              <>
                <span className="badge rounded-pill text-bg-light ms-lg-2">
                  {nombreUsuario ? `${nombreUsuario} · ` : ''}{NOMBRES_ROL[rol]}
                </span>
                <button className="btn btn-outline-light btn-sm ms-lg-2 mt-2 mt-lg-0" type="button" onClick={() => alVerTutorial?.()}>
                  Ver tutorial
                </button>
                <button className="btn btn-outline-light btn-sm ms-lg-2 mt-2 mt-lg-0" type="button" onClick={cerrarSesion}>
                  <i className="bi bi-box-arrow-right" /> Cerrar sesión
                </button>
              </>
            )}
          </div>
        </div>
      </div>
    </nav>
  )
}

export default AppNavbar
