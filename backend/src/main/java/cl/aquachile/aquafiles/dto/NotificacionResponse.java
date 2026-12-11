package cl.aquachile.aquafiles.dto;

import java.time.LocalDateTime;

import cl.aquachile.aquafiles.entity.Notificacion;

public record NotificacionResponse(
        Long id,
        String destinatario,
        String evento,
        String estado,
        String idResend,
        String error,
        LocalDateTime fechaCreacion) {

    public static NotificacionResponse desde(Notificacion notificacion) {
        return new NotificacionResponse(
                notificacion.getId(),
                notificacion.getDestinatario(),
                notificacion.getEvento().name(),
                notificacion.getEstado().name(),
                notificacion.getIdResend(),
                notificacion.getError(),
                notificacion.getFechaCreacion());
    }
}
