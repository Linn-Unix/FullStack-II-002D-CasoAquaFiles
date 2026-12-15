package cl.aquachile.aquafiles.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;

import java.time.LocalDate;
import java.util.Optional;

import org.mockito.ArgumentCaptor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import cl.aquachile.aquafiles.dto.CandidatoRequest;
import cl.aquachile.aquafiles.dto.CandidatoResponse;
import cl.aquachile.aquafiles.entity.Bitacora;
import cl.aquachile.aquafiles.entity.Candidato;
import cl.aquachile.aquafiles.entity.EstadoCandidato;
import cl.aquachile.aquafiles.entity.Rol;
import cl.aquachile.aquafiles.entity.Usuario;
import cl.aquachile.aquafiles.exception.DatoInvalidoException;
import cl.aquachile.aquafiles.exception.ReglaNegocioException;
import cl.aquachile.aquafiles.repository.CandidatoRepository;
import cl.aquachile.aquafiles.repository.BitacoraRepository;
import cl.aquachile.aquafiles.repository.EvaluacionRepository;
import cl.aquachile.aquafiles.repository.OfertaRepository;

@ExtendWith(MockitoExtension.class)
class CandidatoServiceEstadosTest {

    @Mock
    private CandidatoRepository candidatoRepository;

    @Mock
    private BitacoraRepository bitacoraRepository;

    @Mock
    private EvaluacionRepository evaluacionRepository;

    @Mock
    private OfertaRepository ofertaRepository;

    @Mock
    private UsuarioService usuarioService;

    @Mock
    private NotificacionService notificacionService;

    private CandidatoService candidatoService;

    @BeforeEach
    void setUp() {
        candidatoService = new CandidatoService(
                candidatoRepository, evaluacionRepository, ofertaRepository, bitacoraRepository,
                usuarioService, notificacionService);
    }

    @Test
    void derivaUnCandidatoAprobadoYRegistraLaFecha() {
        Candidato candidato = candidato(EstadoCandidato.APROBADO);
        when(candidatoRepository.findById(1L)).thenReturn(Optional.of(candidato));

        CandidatoResponse respuesta = candidatoService.cambiarEstado(1L, EstadoCandidato.DERIVADO);

        assertEquals(EstadoCandidato.DERIVADO, respuesta.estado());
        assertEquals(LocalDate.now(), candidato.getFechaDerivacion());
        verify(candidatoRepository).findById(1L);
        ArgumentCaptor<Bitacora> registro = ArgumentCaptor.forClass(Bitacora.class);
        verify(bitacoraRepository).save(registro.capture());
        assertEquals("CAMBIO_ESTADO", registro.getValue().getAccion());
        assertEquals(EstadoCandidato.APROBADO, registro.getValue().getEstadoAnterior());
        assertEquals(EstadoCandidato.DERIVADO, registro.getValue().getEstadoNuevo());
        assertEquals("sistema", registro.getValue().getUsuarioResponsable());
    }

    @Test
    void finalizaUnCandidatoAgendadoYRegistraLaFecha() {
        Candidato candidato = candidato(EstadoCandidato.AGENDADO);
        when(candidatoRepository.findById(1L)).thenReturn(Optional.of(candidato));

        CandidatoResponse respuesta = candidatoService.cambiarEstado(1L, EstadoCandidato.FINALIZADO);

        assertEquals(EstadoCandidato.FINALIZADO, respuesta.estado());
        assertEquals(LocalDate.now(), candidato.getFechaFinalizacion());
    }

    @Test
    void rechazaUnaTransicionQueNoCorresponde() {
        Candidato candidato = candidato(EstadoCandidato.REVISION);
        when(candidatoRepository.findById(1L)).thenReturn(Optional.of(candidato));

        assertThrows(ReglaNegocioException.class,
                () -> candidatoService.cambiarEstado(1L, EstadoCandidato.FINALIZADO));
        assertEquals(EstadoCandidato.REVISION, candidato.getEstado());
    }

    @Test
    void derivarGuardaElResponsable() {
        Candidato candidato = candidato(EstadoCandidato.APROBADO);
        Usuario evaluador = new Usuario("evaluador", "Luis Herrera", "luis@aquachile.cl", "hash", Rol.EVALUADOR);
        when(candidatoRepository.findById(1L)).thenReturn(Optional.of(candidato));
        when(usuarioService.buscarEvaluadorPorNombre("Luis Herrera")).thenReturn(Optional.of(evaluador));

        CandidatoResponse respuesta = candidatoService.derivar(1L, "  Luis Herrera ");

        assertEquals(EstadoCandidato.DERIVADO, respuesta.estado());
        assertEquals("Luis Herrera", respuesta.responsable());
        ArgumentCaptor<Bitacora> registro = ArgumentCaptor.forClass(Bitacora.class);
        verify(bitacoraRepository).save(registro.capture());
        assertEquals("DERIVACION", registro.getValue().getAccion());
        assertEquals("Responsable: Luis Herrera", registro.getValue().getComentario());
        verify(notificacionService).notificarAsignacion(candidato, evaluador);
    }

    @Test
    void derivarSinResponsableNoCambiaElEstado() {
        assertThrows(DatoInvalidoException.class, () -> candidatoService.derivar(1L, " "));
        verify(candidatoRepository, never()).findById(1L);
    }

    @Test
    void registraCambiosDeObservacionesConElEstadoActual() {
        Candidato candidato = candidato(EstadoCandidato.REVISION);
        candidato.setObservaciones("Observación anterior");
        when(candidatoRepository.findById(1L)).thenReturn(Optional.of(candidato));
        when(candidatoRepository.existsByRutAndIdNot("15.678.432-K", 1L)).thenReturn(false);

        candidatoService.actualizar(1L, new CandidatoRequest(
                "Ana Postulante", "15.678.432-K", "ana@ejemplo.cl", "+56 9 1234 5678",
                "Operaria de planta", "Operaciones", "Puerto Montt", "Cultivo", null,
                "Nueva observación"));

        ArgumentCaptor<Bitacora> registro = ArgumentCaptor.forClass(Bitacora.class);
        verify(bitacoraRepository).save(registro.capture());
        assertEquals("OBSERVACION", registro.getValue().getAccion());
        assertEquals(EstadoCandidato.REVISION, registro.getValue().getEstadoAnterior());
        assertEquals(EstadoCandidato.REVISION, registro.getValue().getEstadoNuevo());
        assertEquals("Nueva observación", registro.getValue().getComentario());
    }

    @Test
    void rechazarDesdeElPanelAvisaAlPostulante() {
        Candidato candidato = candidato(EstadoCandidato.REVISION);
        when(candidatoRepository.findById(1L)).thenReturn(Optional.of(candidato));

        CandidatoResponse respuesta = candidatoService.cambiarEstadoYNotificar(1L, EstadoCandidato.RECHAZADO);

        assertEquals(EstadoCandidato.RECHAZADO, respuesta.estado());
        verify(notificacionService).notificarRechazo(candidato);
        verify(bitacoraRepository).save(any(Bitacora.class));
    }

    @Test
    void agendarDesdeElPanelAvisaElAvanceAlPostulante() {
        Candidato candidato = candidato(EstadoCandidato.DERIVADO);
        when(candidatoRepository.findById(1L)).thenReturn(Optional.of(candidato));

        candidatoService.cambiarEstadoYNotificar(1L, EstadoCandidato.AGENDADO);

        verify(notificacionService).notificarAvance(candidato);
    }

    @Test
    void finalizarDesdeElPanelAvisaElCierreAlPostulante() {
        Candidato candidato = candidato(EstadoCandidato.AGENDADO);
        when(candidatoRepository.findById(1L)).thenReturn(Optional.of(candidato));

        candidatoService.cambiarEstadoYNotificar(1L, EstadoCandidato.FINALIZADO);

        verify(notificacionService).notificarCierre(candidato);
    }

    @Test
    void aprobarEsInternoYNoEnviaCorreo() {
        Candidato candidato = candidato(EstadoCandidato.REVISION);
        when(candidatoRepository.findById(1L)).thenReturn(Optional.of(candidato));

        candidatoService.cambiarEstadoYNotificar(1L, EstadoCandidato.APROBADO);

        verifyNoInteractions(notificacionService);
    }

    @Test
    void unaTransicionInvalidaNoEnviaCorreo() {
        Candidato candidato = candidato(EstadoCandidato.FINALIZADO);
        when(candidatoRepository.findById(1L)).thenReturn(Optional.of(candidato));

        assertThrows(ReglaNegocioException.class,
                () -> candidatoService.cambiarEstadoYNotificar(1L, EstadoCandidato.RECHAZADO));
        verifyNoInteractions(notificacionService);
    }

    private Candidato candidato(EstadoCandidato estado) {
        Candidato candidato = new Candidato();
        candidato.setEstado(estado);
        candidato.setFechaSolicitud(LocalDate.now());
        return candidato;
    }
}
