package cl.aquachile.aquafiles.dto;

import java.time.LocalDateTime;
import java.util.List;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// Nueva fecha (y, opcionalmente, nuevos invitados) de una reserva existente.
public record ReprogramacionRequest(
        @NotNull(message = "La nueva fecha y hora son obligatorias.")
        @Future(message = "La entrevista debe ser en una fecha y hora futura.")
        LocalDateTime inicio,

        @Size(max = 10, message = "No puede haber más de 10 participantes.")
        List<@NotBlank @Email(message = "Hay un correo de participante inválido.") String> participantes,

        @Pattern(regexp = "^$|^https://.+", message = "El enlace de Meet debe empezar con https://")
        @Size(max = 500)
        String urlMeet) {
}
