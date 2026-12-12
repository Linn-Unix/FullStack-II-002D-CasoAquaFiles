import { fireEvent, render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { describe, expect, it, vi } from 'vitest'
import AppNavbar from './AppNavbar'
import { ROLES } from '../data/roles'

function mostrar(rol, nombreUsuario = '', alVerTutorial = () => {}) {
  render(
    <MemoryRouter>
      <AppNavbar rol={rol} nombreUsuario={nombreUsuario} alCerrarSesion={() => {}} alVerTutorial={alVerTutorial} />
    </MemoryRouter>,
  )
}

describe('AppNavbar', () => {
  it('mantiene la marca de texto AquaFiles junto al logo de AquaChile', () => {
    mostrar(null)
    const marca = screen.getByRole('link', { name: /AquaFiles/ })
    expect(marca).toHaveTextContent('AquaFiles')
    expect(screen.getByRole('img', { name: 'Logo de AquaChile' })).toBeInTheDocument()
  })

  it('al postulante no le muestra rol ni "Cerrar sesión", porque no tiene cuenta', () => {
    mostrar(ROLES.POSTULANTE)
    expect(screen.getByRole('link', { name: 'Mi postulación' })).toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'Empleos' })).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: /cerrar sesión/i })).not.toBeInTheDocument()
    expect(screen.queryByText('Postulante')).not.toBeInTheDocument()
  })

  it('sin sesión también muestra "Mi postulación" y "Empleos", sin "Cerrar sesión"', () => {
    mostrar(null)
    expect(screen.getByRole('img', { name: 'Logo de AquaChile' })).toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'Mi postulación' })).toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'Empleos' })).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: /cerrar sesión/i })).not.toBeInTheDocument()
  })

  it('al analista le muestra su nombre, su rol y "Cerrar sesión"', () => {
    mostrar(ROLES.SUPERVISOR, 'Rosa Martínez')
    expect(screen.getByText(/Rosa Martínez/)).toBeInTheDocument()
    expect(screen.getByRole('button', { name: /cerrar sesión/i })).toBeInTheDocument()
    expect(screen.queryByRole('link', { name: 'Empleos' })).not.toBeInTheDocument()
    expect(screen.queryByRole('link', { name: 'Mi postulación' })).not.toBeInTheDocument()
  })

  it('a la jefatura solo le muestra su panel y "Cerrar sesión"', () => {
    mostrar(ROLES.JEFATURA, 'Carolina Fuentes')
    expect(screen.getByRole('link', { name: 'Panel de jefatura' })).toBeInTheDocument()
    expect(screen.queryByRole('link', { name: 'Reclutamiento' })).not.toBeInTheDocument()
    expect(screen.getByText(/Carolina Fuentes · Jefatura/)).toBeInTheDocument()
    expect(screen.getByRole('button', { name: /cerrar sesión/i })).toBeInTheDocument()
  })

  it('al evaluador también le muestra "Cerrar sesión"', () => {
    mostrar(ROLES.PSICOLOGO, 'Luis Herrera')
    expect(screen.getByRole('link', { name: 'Evaluaciones' })).toBeInTheDocument()
    expect(screen.getByRole('button', { name: /cerrar sesión/i })).toBeInTheDocument()
  })

  it('ofrece reabrir el tutorial al personal interno', () => {
    const alVerTutorial = vi.fn()
    mostrar(ROLES.SUPERVISOR, 'Rosa Martínez', alVerTutorial)
    fireEvent.click(screen.getByRole('button', { name: 'Ver tutorial' }))
    expect(alVerTutorial).toHaveBeenCalledOnce()
  })
})
