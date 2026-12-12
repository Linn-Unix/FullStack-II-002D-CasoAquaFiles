import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { useState } from 'react'
import { describe, expect, it } from 'vitest'
import { ROLES } from '../data/roles'
import { guardarSesion } from '../services/sesion'
import TutorialGuiado from './TutorialGuiado'

function TutorialConReapertura({ rol, nombreUsuario }) {
  const [forzarAbierto, setForzarAbierto] = useState(false)
  return (
    <>
      <button type="button" onClick={() => setForzarAbierto(true)}>Abrir guía</button>
      <TutorialGuiado
        rol={rol}
        nombreUsuario={nombreUsuario}
        forzarAbierto={forzarAbierto}
        alCerrar={() => setForzarAbierto(false)}
      />
    </>
  )
}

describe('TutorialGuiado', () => {
  it('abre en primera visita, permite avanzar, guarda el cierre y se puede reabrir', async () => {
    guardarSesion({ token: 'jwt', usuario: 'analista' })
    const usuario = userEvent.setup()
    const { unmount } = render(
      <TutorialConReapertura rol={ROLES.SUPERVISOR} nombreUsuario="Rosa Martínez" />,
    )

    expect(await screen.findByRole('dialog')).toHaveTextContent('Revisa las postulaciones')
    await usuario.click(screen.getByRole('button', { name: 'Siguiente' }))
    expect(screen.getByRole('dialog')).toHaveTextContent('2 de 5')
    await usuario.click(screen.getByRole('button', { name: 'Cerrar tutorial' }))
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument()

    unmount()
    render(<TutorialConReapertura rol={ROLES.SUPERVISOR} nombreUsuario="Rosa Martínez" />)
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument()

    await usuario.click(screen.getByRole('button', { name: 'Abrir guía' }))
    expect(await screen.findByRole('dialog')).toHaveTextContent('Revisa las postulaciones')
  })

  it('presenta pasos propios del rol evaluador', async () => {
    guardarSesion({ token: 'jwt', usuario: 'evaluador' })
    render(<TutorialGuiado rol={ROLES.PSICOLOGO} nombreUsuario="Luis Herrera" />)
    expect(await screen.findByRole('dialog')).toHaveTextContent('Revisa los casos asignados')
  })

  it('presenta una guía de solo consulta para jefatura', async () => {
    guardarSesion({ token: 'jwt', usuario: 'jefatura' })
    render(<TutorialGuiado rol={ROLES.JEFATURA} nombreUsuario="Carolina Fuentes" />)
    expect(await screen.findByRole('dialog')).toHaveTextContent('Consulta el panel de jefatura')
    await userEvent.setup().click(screen.getByRole('button', { name: 'Siguiente' }))
    expect(screen.getByRole('dialog')).toHaveTextContent('Revisa los indicadores')
  })
})
