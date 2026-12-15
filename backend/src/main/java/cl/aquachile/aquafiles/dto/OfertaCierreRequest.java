package cl.aquachile.aquafiles.dto;

import cl.aquachile.aquafiles.entity.MotivoCierreOferta;
import jakarta.validation.constraints.NotNull;

public record OfertaCierreRequest(
        @NotNull(message = "Selecciona un motivo de cierre.")
        MotivoCierreOferta motivo) {
}
