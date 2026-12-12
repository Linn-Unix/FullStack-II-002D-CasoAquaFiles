package cl.aquachile.aquafiles.dto;

import java.time.LocalDateTime;

import cl.aquachile.aquafiles.entity.Bitacora;
import cl.aquachile.aquafiles.entity.EstadoCandidato;

public record BitacoraResponse(
        Long id,
        Long candidatoId,
        String accion,
        EstadoCandidato estadoAnterior,
        EstadoCandidato estadoNuevo,
        String usuarioResponsable,
        String comentario,
        LocalDateTime fecha) {

    public static BitacoraResponse desde(Bitacora bitacora) {
        return new BitacoraResponse(
                bitacora.getId(),
                bitacora.getCandidato().getId(),
                bitacora.getAccion(),
                bitacora.getEstadoAnterior(),
                bitacora.getEstadoNuevo(),
                bitacora.getUsuarioResponsable(),
                bitacora.getComentario(),
                bitacora.getFecha());
    }
}
