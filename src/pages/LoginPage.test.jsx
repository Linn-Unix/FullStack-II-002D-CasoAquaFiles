import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { describe, expect, it, vi } from 'vitest'
import LoginPage from './LoginPage'
import { simularApi, loginApi } from '../test/simularApi'
import { leerSesion } from '../services/sesion'

describe('LoginPage', () => {
  it('selecciona una cuenta simulada y obtiene la sesión JWT del backend', async () => {
    const fetchFalso = simularApi({
      'POST /auth/login': loginApi('analista'),
    })
    const alIniciarSesion = vi.fn()
    const usuario = userEvent.setup()

    render(
      <MemoryRouter initialEntries={['/login']}>
        <Routes>
          <Route
            path="/login"
            element={<LoginPage alIniciarSesion={alIniciarSesion} />}
          />
          <Route path="/supervisor" element={<p>Panel de analista</p>} />
        </Routes>
      </MemoryRouter>,
    )

    await usuario.click(screen.getByRole('button', { name: /analista de reclutamiento \(simulado\)/i }))
    expect(screen.getByLabelText('Usuario')).toHaveValue('analista')
    expect(leerSesion()).toBeNull()

    await usuario.type(screen.getByLabelText('Contraseña'), 'aqua123')
    await usuario.click(screen.getByRole('button', { name: /ingresar/i }))

    expect(await screen.findByText('Panel de analista')).toBeInTheDocument()
    expect(alIniciarSesion).toHaveBeenCalledWith(expect.objectContaining({
      usuario: 'analista',
      token: 'token-de-prueba',
    }))
    expect(leerSesion().token).toBe('token-de-prueba')
    await waitFor(() => expect(fetchFalso).toHaveBeenCalledTimes(1))
    expect(JSON.parse(fetchFalso.mock.calls[0][1].body)).toEqual({
      usuario: 'analista',
      clave: 'aqua123',
    })
  })
})
