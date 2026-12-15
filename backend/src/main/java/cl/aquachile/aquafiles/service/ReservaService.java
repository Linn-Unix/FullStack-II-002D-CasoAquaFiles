package cl.aquachile.aquafiles.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl.aquachile.aquafiles.dto.ReprogramacionRequest;
import cl.aquachile.aquafiles.dto.ReservaRequest;
import cl.aquachile.aquafiles.dto.ReservaResponse;
import cl.aquachile.aquafiles.entity.Candidato;
import cl.aquachile.aquafiles.entity.EstadoCandidato;
import cl.aquachile.aquafiles.entity.Reserva;
import cl.aquachile.aquafiles.exception.RecursoNoEncontradoException;
import cl.aquachile.aquafiles.exception.ReglaNegocioException;
import cl.aquachile.aquafiles.repository.EvaluacionRepository;
import cl.aquachile.aquafiles.repository.ReservaRepository;

// Reservas de entrevista en Google Calendar.
// El evento lo crea el frontend con la cuenta de Google del evaluador; aquí se guarda y se mantiene
// consistente con la evaluación (misma fecha) y con el estado del candidato (Agendado).
@Service
public class ReservaService {

    static final int DURACION_POR_DEFECTO = 30;

    private final ReservaRepository reservaRepository;
    private final CandidatoService candidatoService;
    private final EvaluacionRepository evaluacionRepository;
    private final NotificacionService notificacionService;

    public ReservaService(ReservaRepository reservaRepository, CandidatoService candidatoService,
                          EvaluacionRepository evaluacionRepository, NotificacionService notificacionService) {
        this.reservaRepository = reservaRepository;
        this.candidatoService = candidatoService;
        this.evaluacionRepository = evaluacionRepository;
        this.notificacionService = notificacionService;
    }

    @Transactional(readOnly = true)
    public List<ReservaResponse> buscarPorCandidato(Long candidatoId) {
        return reservaRepository.findByCandidatoId(candidatoId).map(ReservaResponse::desde).stream().toList();
    }

    // 1. Guarda la reserva recién creada en Google Calendar.
    @Transactional
    public ReservaResponse crear(ReservaRequest datos, String usuario) {
        Candidato candidato = candidatoService.buscarEntidad(datos.candidatoId());
        validarQueSePuedeAgendar(candidato);
        if (reservaRepository.existsByCandidatoId(candidato.getId())) {
            throw new ReglaNegocioException("Este candidato ya tiene una entrevista reservada. Reprográmala en vez de crear otra.");
        }

        int duracion = datos.duracionMinutos() == null ? DURACION_POR_DEFECTO : datos.duracionMinutos();
        Reserva reserva = reservaRepository.save(new Reserva(candidato, datos.eventoId().trim(), datos.inicio(), duracion,
                datos.participantes(), vacioANull(datos.urlMeet()), vacioANull(datos.urlEvento()), usuario));

        // Si la fecha ya estaba guardada en la evaluación, el correo de "entrevista agendada" ya se envió.
        sincronizarEvaluacion(candidato, datos.inicio().toLocalDate(), false);
        return ReservaResponse.desde(reserva);
    }

    // 2. Reprograma la misma reserva (el frontend ya movió el evento en Google Calendar).
    @Transactional
    public ReservaResponse reprogramar(Long id, ReprogramacionRequest datos) {
        Reserva reserva = reservaRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la reserva " + id + "."));
        Candidato candidato = reserva.getCandidato();
        validarQueSePuedeAgendar(candidato);

        reserva.reprogramar(datos.inicio(), datos.participantes(), vacioANull(datos.urlMeet()));
        // Al reprogramar siempre se avisa al candidato, aunque solo cambie la hora.
        sincronizarEvaluacion(candidato, datos.inicio().toLocalDate(), true);
        return ReservaResponse.desde(reserva);
    }

    private void validarQueSePuedeAgendar(Candidato candidato) {
        EstadoCandidato estado = candidato.getEstado();
        if (estado == EstadoCandidato.FINALIZADO || estado == EstadoCandidato.RECHAZADO) {
            throw new ReglaNegocioException("El proceso de este candidato está cerrado; no se puede agendar ni reprogramar.");
        }
        if (estado != EstadoCandidato.DERIVADO && estado != EstadoCandidato.AGENDADO) {
            throw new ReglaNegocioException("Primero el analista debe derivar al candidato al evaluador.");
        }
    }

    // La evaluación guarda la misma fecha de la reserva y el candidato queda Agendado.
    private void sincronizarEvaluacion(Candidato candidato, LocalDate fecha, boolean reprogramada) {
        boolean estabaAgendado = candidato.getEstado() == EstadoCandidato.AGENDADO;
        evaluacionRepository.findByCandidatoId(candidato.getId()).ifPresent(evaluacion -> {
            boolean cambioFecha = !Objects.equals(evaluacion.getFechaEntrevista(), fecha);
            evaluacion.setFechaEntrevista(fecha);
            if (reprogramada || cambioFecha) {
                notificacionService.notificarEntrevista(candidato, fecha, reprogramada || estabaAgendado);
            }
        });
        if (!estabaAgendado) {
            candidatoService.cambiarEstado(candidato.getId(), EstadoCandidato.AGENDADO);
        }
    }

    private static String vacioANull(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }
}
