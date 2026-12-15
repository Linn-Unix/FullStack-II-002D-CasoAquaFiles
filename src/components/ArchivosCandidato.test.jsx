import { fireEvent, render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import { guardarSesion } from '../services/sesion'
import { simularApi } from '../test/simularApi'
import ArchivosCandidato, { notasComoArchivo } from './ArchivosCandidato'

const cv = { id: 9, nombreOriginal: 'cv_tomas.pdf', categoria: 'CV', carpeta: 'tomas-fuentes-5' }

describe('ArchivosCandidato', () => {
  it('sin sesión solo muestra el nombre del CV', () => {
    render(<ArchivosCandidato candidatoId={5} nombreCv="cv_demo.pdf" />)
    expect(screen.getByText('cv_demo.pdf')).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: /descargar/i })).not.toBeInTheDocument()
  })

  it('muestra la carpeta del postulante y descarga el CV con el token', async () => {
    const usuario = userEvent.setup()
    guardarSesion({ token: 'token-de-prueba', rol: 'supervisor' })
    const fetchFalso = simularApi({ 'GET /candidatos/5/archivos': { cuerpo: [cv, { ...cv, id: 10, nombreOriginal: 'informe.pdf', categoria: 'INFORME' }] } })
    vi.stubGlobal('URL', { ...URL, createObjectURL: vi.fn(() => 'blob:cv'), revokeObjectURL: vi.fn() })
    render(<ArchivosCandidato candidatoId={5} nombreCv="cv_tomas.pdf" />)

    expect(await screen.findAllByText(/carpeta tomas-fuentes-5/i)).toHaveLength(2)
    expect(screen.getByText(/informe psicolaboral/i)).toBeInTheDocument()

    fetchFalso.mockResolvedValueOnce({ ok: true, status: 200, blob: async () => new Blob(['pdf']) })
    await usuario.click(screen.getByRole('button', { name: /descargar cv_tomas.pdf/i }))

    const [url, opciones] = fetchFalso.mock.calls.at(-1)
    expect(url).toMatch(/\/archivos\/9\/descargar$/)
    expect(opciones.headers.Authorization).toBe('Bearer token-de-prueba')
  })

  it('avisa si la descarga falla', async () => {
    const usuario = userEvent.setup()
    guardarSesion({ token: 'token-de-prueba', rol: 'supervisor' })
    const fetchFalso = simularApi({ 'GET /candidatos/5/archivos': { cuerpo: [cv] } })
    render(<ArchivosCandidato candidatoId={5} nombreCv="cv_tomas.pdf" />)
    await screen.findByText(/carpeta tomas-fuentes-5/i)

    fetchFalso.mockResolvedValueOnce({ ok: false, status: 403 })
    await usuario.click(screen.getByRole('button', { name: /descargar/i }))
    expect(await screen.findByText(/no tienes permiso/i)).toBeInTheDocument()

    fetchFalso.mockRejectedValueOnce(new Error('red'))
    await usuario.click(screen.getByRole('button', { name: /descargar/i }))
    expect(await screen.findByText(/no se pudo conectar/i)).toBeInTheDocument()
  })

  it('exige autorización y guarda las anotaciones en la carpeta', async () => {
    const usuario = userEvent.setup()
    guardarSesion({ token: 'token-de-prueba', rol: 'evaluador' })
    const fetchFalso = simularApi({
      'GET /candidatos/5/archivos': { cuerpo: [] },
      'POST /candidatos/5/archivos/anotaciones': (opciones) => ({
        status: 201,
        cuerpo: {
          id: 11,
          candidatoId: 5,
          nombreOriginal: opciones.body.get('archivo').name,
          categoria: 'ANOTACIONES',
          autorizacionRegistrada: opciones.body.get('autorizado') === 'true',
          carpeta: 'tomas-fuentes-5',
        },
      }),
    })
    render(
      <ArchivosCandidato
        candidatoId={5}
        nombreCv="cv_tomas.pdf"
        permitirSubirAnotaciones
      />,
    )

    const archivo = new File(['entrevista'], 'transcripcion.txt', { type: 'text/plain' })
    await usuario.upload(screen.getByLabelText(/subir anotaciones/i), archivo)
    const formulario = screen.getByLabelText(/transcripcion.txt/i).closest('form')
    expect(screen.getByRole('button', { name: 'Guardar anotaciones' })).toBeDisabled()

    const autorizacion = screen.getByRole('checkbox', { name: /candidato autorizó/i })
    await usuario.click(autorizacion)
    expect(autorizacion).toBeChecked()
    expect(screen.getByLabelText(/transcripcion.txt/i).files).toHaveLength(1)
    fireEvent.submit(formulario)

    expect(fetchFalso.mock.calls.some(([url]) => url.endsWith('/archivos/anotaciones'))).toBe(true)
    expect(await screen.findByText(/anotaciones guardadas/i)).toBeInTheDocument()
    expect(screen.getByText('transcripcion.txt', { selector: 'strong' })).toBeInTheDocument()
    expect(screen.getByText(/autorización registrada/i)).toBeInTheDocument()
    const envio = fetchFalso.mock.calls.find(([url]) => url.endsWith('/archivos/anotaciones'))
    expect(envio[1].body.get('autorizado')).toBe('true')
  })

  it('guarda las notas escritas durante la entrevista como archivo de texto', async () => {
    const usuario = userEvent.setup()
    localStorage.clear()
    guardarSesion({ token: 'token-de-prueba', rol: 'evaluador' })
    const fetchFalso = simularApi({
      'GET /candidatos/6/archivos': { cuerpo: [] },
      'POST /candidatos/6/archivos/anotaciones': (opciones) => ({
        status: 201,
        cuerpo: {
          id: 12,
          candidatoId: 6,
          nombreOriginal: opciones.body.get('archivo').name,
          categoria: 'ANOTACIONES',
          autorizacionRegistrada: true,
          carpeta: 'ana-rojas-6',
        },
      }),
    })
    render(<ArchivosCandidato candidatoId={6} nombreCv="cv_ana.pdf" permitirSubirAnotaciones />)

    const notas = screen.getByLabelText(/notas durante la entrevista/i)
    await usuario.type(notas, 'Explica con claridad su experiencia en turnos.')
    expect(localStorage.getItem('aquafiles-notas-entrevista-6')).toMatch(/experiencia en turnos/)
    expect(screen.getByRole('button', { name: 'Guardar anotaciones' })).toBeDisabled()

    await usuario.click(screen.getByRole('checkbox', { name: /candidato autorizó/i }))
    await usuario.click(screen.getByRole('button', { name: 'Guardar anotaciones' }))

    expect(await screen.findByText(/anotaciones guardadas/i)).toBeInTheDocument()
    const envio = fetchFalso.mock.calls.find(([url]) => url.endsWith('/archivos/anotaciones'))
    const archivo = envio[1].body.get('archivo')
    expect(archivo.name).toMatch(/^notas-entrevista-.*\.txt$/)
    expect(await archivo.text()).toBe('Explica con claridad su experiencia en turnos.')
    expect(notas).toHaveValue('')
    expect(localStorage.getItem('aquafiles-notas-entrevista-6')).toBeNull()
  })

  it('recupera el borrador de notas al volver a abrir la ficha', () => {
    localStorage.setItem('aquafiles-notas-entrevista-7', 'Borrador pendiente')
    guardarSesion({ token: 'token-de-prueba', rol: 'evaluador' })
    simularApi({ 'GET /candidatos/7/archivos': { cuerpo: [] } })
    render(<ArchivosCandidato candidatoId={7} nombreCv="cv.pdf" permitirSubirAnotaciones />)
    expect(screen.getByLabelText(/notas durante la entrevista/i)).toHaveValue('Borrador pendiente')
    localStorage.clear()
  })

  it('nombra el archivo de notas con la fecha y hora', () => {
    const archivo = notasComoArchivo('Hola', new Date('2026-12-15T10:30:00Z'))
    expect(archivo.name).toBe('notas-entrevista-2026-12-15_10-30.txt')
    expect(archivo.type).toBe('text/plain')
  })
})
