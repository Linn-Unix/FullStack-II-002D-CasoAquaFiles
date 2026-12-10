package cl.aquachile.aquafiles.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import cl.aquachile.aquafiles.dto.CandidatoResponse;
import cl.aquachile.aquafiles.entity.Candidato;
import cl.aquachile.aquafiles.entity.EstadoCandidato;
import cl.aquachile.aquafiles.entity.Rol;
import cl.aquachile.aquafiles.entity.Usuario;
import cl.aquachile.aquafiles.exception.DatoInvalidoException;
import cl.aquachile.aquafiles.exception.ReglaNegocioException;
import cl.aquachile.aquafiles.repository.CandidatoRepository;
import cl.aquachile.aquafiles.repository.EvaluacionRepository;
import cl.aquachile.aquafiles.repository.OfertaRepository;

@ExtendWith(MockitoExtension.class)
class CandidatoServiceEstadosTest {

    @Mock
    private CandidatoRepository candidatoRepository;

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
                candidatoRepository, evaluacionRepository, ofertaRepository, usuarioService, notificacionService);
    }

    @Test
    void derivaUnCandidatoAprobadoYRegistraLaFecha() {
        Candidato candidato = candidato(EstadoCandidato.APROBADO);
        when(candidatoRepository.findById(1L)).thenReturn(Optional.of(candidato));

        CandidatoResponse respuesta = candidatoService.cambiarEstado(1L, EstadoCandidato.DERIVADO);

        assertEquals(EstadoCandidato.DERIVADO, respuesta.estado());
        assertEquals(LocalDate.now(), candidato.getFechaDerivacion());
        verify(candidatoRepository).findById(1L);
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
        verify(notificacionService).notificarAsignacion(candidato, evaluador);
    }

    @Test
    void derivarSinResponsableNoCambiaElEstado() {
        assertThrows(DatoInvalidoException.class, () -> candidatoService.derivar(1L, " "));
        verify(candidatoRepository, never()).findById(1L);
    }

    private Candidato candidato(EstadoCandidato estado) {
        Candidato candidato = new Candidato();
        candidato.setEstado(estado);
        candidato.setFechaSolicitud(LocalDate.now());
        return candidato;
    }
}
