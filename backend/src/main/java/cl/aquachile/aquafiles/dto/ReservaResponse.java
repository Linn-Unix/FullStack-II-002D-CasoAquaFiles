package cl.aquachile.aquafiles.dto;

import java.time.LocalDateTime;
import java.util.List;

import cl.aquachile.aquafiles.entity.EstadoReserva;
import cl.aquachile.aquafiles.entity.Reserva;

public record ReservaResponse(
        Long id,
        Long candidatoId,
        String eventoId,
        LocalDateTime inicio,
        int duracionMinutos,
        List<String> participantes,
        String urlMeet,
        String urlEvento,
        EstadoReserva estado,
        String creadaPor,
        LocalDateTime fechaCreacion,
        LocalDateTime fechaModificacion) {

    public static ReservaResponse desde(Reserva reserva) {
        return new ReservaResponse(reserva.getId(), reserva.getCandidato().getId(), reserva.getEventoId(),
                reserva.getInicio(), reserva.getDuracionMinutos(), reserva.getParticipantes(), reserva.getUrlMeet(),
                reserva.getUrlEvento(), reserva.getEstado(), reserva.getCreadaPor(), reserva.getFechaCreacion(),
                reserva.getFechaModificacion());
    }
}
