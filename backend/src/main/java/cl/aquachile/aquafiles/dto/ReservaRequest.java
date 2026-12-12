package cl.aquachile.aquafiles.dto;

import java.time.LocalDateTime;
import java.util.List;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// Datos que envía el frontend después de crear el evento en Google Calendar.
public record ReservaRequest(
        @NotNull(message = "El candidato es obligatorio.")
        Long candidatoId,

        @NotBlank(message = "Falta el identificador del evento de Google Calendar.")
        @Size(max = 255)
        String eventoId,

        @NotNull(message = "La fecha y hora de la entrevista son obligatorias.")
        @Future(message = "La entrevista debe ser en una fecha y hora futura.")
        LocalDateTime inicio,

        @Min(value = 15, message = "La entrevista debe durar al menos 15 minutos.")
        @Max(value = 240, message = "La entrevista no puede durar más de 240 minutos.")
        Integer duracionMinutos,

        @NotEmpty(message = "Agrega al menos un participante.")
        @Size(max = 10, message = "No puede haber más de 10 participantes.")
        List<@NotBlank @Email(message = "Hay un correo de participante inválido.") String> participantes,

        @Pattern(regexp = "^$|^https://.+", message = "El enlace de Meet debe empezar con https://")
        @Size(max = 500)
        String urlMeet,

        @Pattern(regexp = "^$|^https://.+", message = "El enlace del evento debe empezar con https://")
        @Size(max = 500)
        String urlEvento) {
}
