package cl.aquachile.aquafiles.service;

import java.time.LocalDate;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.util.HtmlUtils;

import cl.aquachile.aquafiles.dto.NotificacionResponse;
import cl.aquachile.aquafiles.entity.Candidato;
import cl.aquachile.aquafiles.entity.EventoNotificacion;
import cl.aquachile.aquafiles.entity.Notificacion;
import cl.aquachile.aquafiles.entity.Rol;
import cl.aquachile.aquafiles.entity.Usuario;
import cl.aquachile.aquafiles.repository.NotificacionRepository;

@Service
public class NotificacionService {

    private static final Logger LOGGER = LoggerFactory.getLogger(NotificacionService.class);
    private static final int MAXIMO_ERROR = 1000;

    private final ClienteResend clienteResend;
    private final NotificacionRepository notificacionRepository;
    private final UsuarioService usuarioService;
    // Si tiene un correo, TODOS los avisos se envían a esa casilla de prueba autorizada en lugar del
    // destinatario real (las cuentas @aquachile.cl de prueba son ficticias y el dominio es real).
    private final String destinatarioPruebas;

    @Autowired
    public NotificacionService(ClienteResend clienteResend,
                               NotificacionRepository notificacionRepository,
                               UsuarioService usuarioService,
                               @Value("${app.resend.destinatario-pruebas:}") String destinatarioPruebas) {
        this.clienteResend = clienteResend;
        this.notificacionRepository = notificacionRepository;
        this.usuarioService = usuarioService;
        this.destinatarioPruebas = destinatarioPruebas == null ? "" : destinatarioPruebas.trim();
        if (!this.destinatarioPruebas.isEmpty()) {
            LOGGER.info("Modo de prueba de correos: todos los avisos se envían a la casilla de prueba configurada.");
        }
    }

    public NotificacionService(ClienteResend clienteResend,
                               NotificacionRepository notificacionRepository,
                               UsuarioService usuarioService) {
        this(clienteResend, notificacionRepository, usuarioService, "");
    }

    public void notificarPostulacion(Candidato candidato) {
        enviar(
                candidato.getCorreo(),
                EventoNotificacion.POSTULACION_RECIBIDA,
                "Recibimos tu postulación en AquaFiles",
                "Hola, " + candidato.getNombre() + ". Recibimos tu postulación y el equipo revisará tus antecedentes.");

        List<Usuario> analistas = usuarioService.usuariosActivosPorRol(Rol.ANALISTA);
        if (analistas.isEmpty()) {
            LOGGER.warn("No hay analistas activos para notificar una nueva postulación.");
            return;
        }
        for (Usuario analista : analistas) {
            enviar(
                    analista.getCorreo(),
                    EventoNotificacion.NUEVA_POSTULACION_ANALISTA,
                    "Nueva postulación recibida",
                    "Se recibió una postulación para el cargo " + candidato.getCargo() + ".");
        }
    }

    public void notificarAsignacion(Candidato candidato, Usuario evaluador) {
        enviar(
                evaluador.getCorreo(),
                EventoNotificacion.EVALUADOR_ASIGNADO,
                "Tienes un nuevo caso asignado",
                "Se te asignó un caso para el cargo " + candidato.getCargo() + ".");
    }

    public void notificarEntrevista(Candidato candidato, LocalDate fecha, boolean reprogramada) {
        EventoNotificacion evento = reprogramada
                ? EventoNotificacion.ENTREVISTA_REPROGRAMADA
                : EventoNotificacion.ENTREVISTA_AGENDADA;
        String mensaje = reprogramada
                ? "La fecha de tu entrevista fue actualizada al " + fecha + "."
                : "Tu entrevista quedó agendada para el " + fecha + ".";
        enviar(candidato.getCorreo(), evento, "Actualización de tu proceso en AquaFiles", mensaje);
    }

    public void notificarCierre(Candidato candidato) {
        enviar(
                candidato.getCorreo(),
                EventoNotificacion.PROCESO_CERRADO,
                "Actualización de tu proceso en AquaFiles",
                "El proceso de evaluación asociado a tu postulación ha finalizado. Gracias por participar.");
    }

    // Rechazo en el filtro técnico: mensaje respetuoso, sin dar detalles internos de la evaluación.
    public void notificarRechazo(Candidato candidato) {
        enviar(
                candidato.getCorreo(),
                EventoNotificacion.POSTULACION_RECHAZADA,
                "Resultado de tu postulación en AquaFiles",
                "Hola, " + candidato.getNombre() + ". Agradecemos sinceramente tu interés en el cargo "
                        + candidato.getCargo() + " y el tiempo que dedicaste a postular. "
                        + "Después de revisar tus antecedentes, en esta oportunidad no continuaremos con tu "
                        + "postulación. Tus datos quedarán disponibles para futuros procesos y te invitamos a "
                        + "revisar nuevas ofertas en nuestro portal de empleos.");
    }

    // Avance a la etapa de entrevista cuando el estado cambia sin una fecha asociada.
    public void notificarAvance(Candidato candidato) {
        enviar(
                candidato.getCorreo(),
                EventoNotificacion.AVANCE_PROCESO,
                "Tu postulación avanzó en AquaFiles",
                "Hola, " + candidato.getNombre() + ". Tu postulación al cargo " + candidato.getCargo()
                        + " avanzó a la etapa de entrevista. Pronto te enviaremos la fecha y el enlace de la reunión.");
    }

    public List<NotificacionResponse> listarRecientes() {
        return notificacionRepository.findTop100ByOrderByFechaCreacionDesc().stream()
                .map(NotificacionResponse::desde)
                .toList();
    }

    private void enviar(String destinatario, EventoNotificacion evento, String asunto, String mensaje) {
        Notificacion registro = new Notificacion(destinatario, evento);
        boolean modoPrueba = !destinatarioPruebas.isEmpty();
        String enviarA = modoPrueba ? destinatarioPruebas : destinatario;
        String asuntoFinal = modoPrueba ? "[Prueba · para " + destinatario + "] " + asunto : asunto;
        String cuerpo = modoPrueba
                ? plantilla(mensaje, "Correo de prueba. Destinatario original: " + destinatario + ".")
                : plantilla(mensaje, null);
        try {
            String idResend = clienteResend.enviar(enviarA, asuntoFinal, cuerpo);
            registro.marcarEnviado(idResend);
        } catch (RestClientResponseException error) {
            int codigo = error.getStatusCode().value();
            LOGGER.warn("Resend respondió HTTP {} para el evento {}.", codigo, evento);
            marcarError(registro, "Resend respondió HTTP " + codigo + ".");
        } catch (RestClientException error) {
            LOGGER.warn("No se pudo conectar con Resend para el evento {}: {}", evento, error.getMessage());
            marcarError(registro, "No se pudo conectar con Resend (" + error.getClass().getSimpleName() + ").");
        } catch (IllegalStateException error) {
            LOGGER.warn("No se pudo enviar el evento {} ({}).", evento, error.getClass().getSimpleName());
            marcarError(registro, error.getMessage());
        }
        notificacionRepository.save(registro);
    }

    private void marcarError(Notificacion registro, String detalle) {
        String mensaje = detalle == null || detalle.isBlank() ? "Error de envío sin detalle." : detalle;
        registro.marcarError(mensaje.substring(0, Math.min(mensaje.length(), MAXIMO_ERROR)));
    }

    private String plantilla(String mensaje, String avisoPrueba) {
        String aviso = avisoPrueba == null ? ""
                : "<p style=\"background:#fff4e5;padding:8px;border-radius:4px;\">" + HtmlUtils.htmlEscape(avisoPrueba) + "</p>";
        return """
                <!doctype html>
                <html lang="es">
                  <body style="font-family: Arial, sans-serif; color: #17324d; line-height: 1.5;">
                    <main style="max-width: 600px; margin: 0 auto; padding: 24px;">
                      %s
                      <p><strong>AquaFiles · AquaChile</strong></p>
                      <p>%s</p>
                    </main>
                  </body>
                </html>
                """.formatted(aviso, HtmlUtils.htmlEscape(mensaje));
    }
}
