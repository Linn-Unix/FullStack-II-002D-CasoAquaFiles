package cl.aquachile.aquafiles.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import cl.aquachile.aquafiles.dto.ReprogramacionRequest;
import cl.aquachile.aquafiles.dto.ReservaRequest;
import cl.aquachile.aquafiles.dto.ReservaResponse;
import cl.aquachile.aquafiles.entity.Candidato;
import cl.aquachile.aquafiles.entity.EstadoCandidato;
import cl.aquachile.aquafiles.entity.EstadoReserva;
import cl.aquachile.aquafiles.entity.Evaluacion;
import cl.aquachile.aquafiles.entity.Reserva;
import cl.aquachile.aquafiles.exception.ReglaNegocioException;
import cl.aquachile.aquafiles.repository.EvaluacionRepository;
import cl.aquachile.aquafiles.repository.ReservaRepository;

class ReservaServiceTest {

    private static final LocalDateTime INICIO = LocalDateTime.now().plusDays(3).withHour(10).withMinute(0).withSecond(0).withNano(0);

    private ReservaRepository reservaRepository;
    private CandidatoService candidatoService;
    private EvaluacionRepository evaluacionRepository;
    private NotificacionService notificacionService;
    private ReservaService servicio;
    private Candidato candidato;
    private Evaluacion evaluacion;

    @BeforeEach
    void preparar() throws Exception {
        reservaRepository = mock(ReservaRepository.class);
        candidatoService = mock(CandidatoService.class);
        evaluacionRepository = mock(EvaluacionRepository.class);
        notificacionService = mock(NotificacionService.class);
        servicio = new ReservaService(reservaRepository, candidatoService, evaluacionRepository, notificacionService);

        candidato = new Candidato();
        asignarId(candidato, 7L);
        candidato.setNombre("Ignacio Paredes");
        candidato.setEstado(EstadoCandidato.DERIVADO);
        evaluacion = new Evaluacion(candidato);

        when(candidatoService.buscarEntidad(7L)).thenReturn(candidato);
        when(evaluacionRepository.findByCandidatoId(7L)).thenReturn(Optional.of(evaluacion));
        when(reservaRepository.save(any(Reserva.class))).thenAnswer(invocacion -> invocacion.getArgument(0));
    }

    @Test
    void alCrearGuardaLaReservaAgendaAlCandidatoYSincronizaLaFecha() {
        ReservaResponse respuesta = servicio.crear(solicitud(null), "evaluador");

        assertThat(respuesta.estado()).isEqualTo(EstadoReserva.AGENDADA);
        assertThat(respuesta.duracionMinutos()).isEqualTo(30);
        assertThat(respuesta.participantes()).containsExactly("postulante@correo.cl", "luis@aquachile.cl");
        assertThat(evaluacion.getFechaEntrevista()).isEqualTo(INICIO.toLocalDate());
        verify(candidatoService).cambiarEstado(7L, EstadoCandidato.AGENDADO);
        // Es la primera vez que se fija la fecha: se avisa al candidato.
        verify(notificacionService).notificarEntrevista(candidato, INICIO.toLocalDate(), false);
    }

    @Test
    void siLaFechaYaEstabaAgendadaNoRepiteElCorreo() {
        candidato.setEstado(EstadoCandidato.AGENDADO);
        evaluacion.setFechaEntrevista(INICIO.toLocalDate());

        servicio.crear(solicitud(45), "evaluador");

        verify(notificacionService, never()).notificarEntrevista(any(), any(), anyBoolean());
        verify(candidatoService, never()).cambiarEstado(any(), any());
    }

    @Test
    void noPermiteDosReservasNiAgendarProcesosCerrados() {
        when(reservaRepository.existsByCandidatoId(7L)).thenReturn(true);
        assertThatThrownBy(() -> servicio.crear(solicitud(null), "evaluador"))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("Reprográmala");

        candidato.setEstado(EstadoCandidato.FINALIZADO);
        assertThatThrownBy(() -> servicio.crear(solicitud(null), "evaluador"))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("cerrado");

        candidato.setEstado(EstadoCandidato.REVISION);
        assertThatThrownBy(() -> servicio.crear(solicitud(null), "evaluador"))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("derivar");
    }

    @Test
    void reprogramarCambiaLaFechaLosInvitadosYAvisaAlCandidato() {
        candidato.setEstado(EstadoCandidato.AGENDADO);
        Reserva reserva = new Reserva(candidato, "evento-1", INICIO, 30, List.of("postulante@correo.cl"),
                "https://meet.google.com/abc", null, "evaluador");
        when(reservaRepository.findById(3L)).thenReturn(Optional.of(reserva));
        LocalDateTime nuevoInicio = INICIO.plusDays(2).withHour(16);

        ReservaResponse respuesta = servicio.reprogramar(3L, new ReprogramacionRequest(nuevoInicio,
                List.of("Postulante@Correo.cl", "andrea@aquachile.cl"), "https://meet.google.com/nuevo"));

        assertThat(respuesta.estado()).isEqualTo(EstadoReserva.REPROGRAMADA);
        assertThat(respuesta.inicio()).isEqualTo(nuevoInicio);
        assertThat(respuesta.eventoId()).isEqualTo("evento-1");
        assertThat(respuesta.participantes()).containsExactly("postulante@correo.cl", "andrea@aquachile.cl");
        assertThat(respuesta.urlMeet()).isEqualTo("https://meet.google.com/nuevo");
        assertThat(evaluacion.getFechaEntrevista()).isEqualTo(nuevoInicio.toLocalDate());
        verify(notificacionService).notificarEntrevista(candidato, nuevoInicio.toLocalDate(), true);
    }

    @Test
    void consultaDevuelveUnaListaVaciaSiNoHayReserva() {
        when(reservaRepository.findByCandidatoId(7L)).thenReturn(Optional.empty());
        assertThat(servicio.buscarPorCandidato(7L)).isEmpty();
    }

    private ReservaRequest solicitud(Integer duracion) {
        return new ReservaRequest(7L, " evento-1 ", INICIO, duracion, List.of("postulante@correo.cl", "luis@aquachile.cl"),
                "https://meet.google.com/abc", "");
    }

    private static void asignarId(Candidato candidato, Long id) throws Exception {
        Field campo = Candidato.class.getDeclaredField("id");
        campo.setAccessible(true);
        campo.set(candidato, id);
    }
}
