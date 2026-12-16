package cl.aquachile.aquafiles.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.web.client.RestClientResponseException;

import cl.aquachile.aquafiles.entity.Candidato;
import cl.aquachile.aquafiles.entity.EstadoNotificacion;
import cl.aquachile.aquafiles.entity.EventoNotificacion;
import cl.aquachile.aquafiles.entity.Notificacion;
import cl.aquachile.aquafiles.entity.Rol;
import cl.aquachile.aquafiles.entity.Usuario;
import cl.aquachile.aquafiles.repository.NotificacionRepository;

@ExtendWith(MockitoExtension.class)
class NotificacionServiceTest {

    @Mock
    private ClienteResend clienteResend;

    @Mock
    private NotificacionRepository notificacionRepository;

    @Mock
    private UsuarioService usuarioService;

    private NotificacionService notificacionService;

    @BeforeEach
    void setUp() {
        notificacionService = new NotificacionService(
                clienteResend, notificacionRepository, usuarioService);
    }

    @Test
    void registraConfirmacionYAvisoAlAnalistaCuandoResendResponde() {
        when(usuarioService.usuariosActivosPorRol(Rol.ANALISTA)).thenReturn(List.of(
                new Usuario("analista", "Rosa Martínez", "rosa@aquachile.cl", "hash", Rol.ANALISTA)));
        when(clienteResend.enviar(anyString(), anyString(), anyString()))
                .thenReturn("resend-1", "resend-2");

        notificacionService.notificarPostulacion(candidato());

        ArgumentCaptor<Notificacion> registros = ArgumentCaptor.forClass(Notificacion.class);
        verify(notificacionRepository, times(2)).save(registros.capture());
        List<Notificacion> guardados = registros.getAllValues();
        assertEquals(EstadoNotificacion.ENVIADO, guardados.get(0).getEstado());
        assertEquals(EventoNotificacion.POSTULACION_RECIBIDA, guardados.get(0).getEvento());
        assertEquals("postulante@example.test", guardados.get(0).getDestinatario());
        assertEquals("resend-1", guardados.get(0).getIdResend());
        assertEquals(EstadoNotificacion.ENVIADO, guardados.get(1).getEstado());
        assertEquals(EventoNotificacion.NUEVA_POSTULACION_ANALISTA, guardados.get(1).getEvento());
        assertEquals("rosa@aquachile.cl", guardados.get(1).getDestinatario());
    }

    @Test
    void enModoPruebaEnviaTodoALaCasillaAutorizadaYConservaElDestinatarioOriginal() {
        NotificacionService modoPrueba = new NotificacionService(
                clienteResend, notificacionRepository, usuarioService, " equipo.prueba@gmail.com ");
        when(clienteResend.enviar(anyString(), anyString(), anyString())).thenReturn("resend-9");

        modoPrueba.notificarRechazo(candidato());

        ArgumentCaptor<String> para = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> asunto = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> cuerpo = ArgumentCaptor.forClass(String.class);
        verify(clienteResend).enviar(para.capture(), asunto.capture(), cuerpo.capture());
        assertEquals("equipo.prueba@gmail.com", para.getValue());
        assertTrue(asunto.getValue().startsWith("[Prueba · para " + candidato().getCorreo() + "]"));
        assertTrue(cuerpo.getValue().contains("Destinatario original: " + candidato().getCorreo()));

        ArgumentCaptor<Notificacion> registro = ArgumentCaptor.forClass(Notificacion.class);
        verify(notificacionRepository).save(registro.capture());
        assertEquals(candidato().getCorreo(), registro.getValue().getDestinatario());
    }

    @Test
    void registraErrorYNoPropagaFallosHttpDeResend() {
        when(usuarioService.usuariosActivosPorRol(Rol.ANALISTA)).thenReturn(List.of());
        when(clienteResend.enviar(anyString(), anyString(), anyString()))
                .thenThrow(new RestClientResponseException(
                        "Resend falló", 503, "Service Unavailable",
                        HttpHeaders.EMPTY, new byte[0], StandardCharsets.UTF_8));

        notificacionService.notificarPostulacion(candidato());

        ArgumentCaptor<Notificacion> registro = ArgumentCaptor.forClass(Notificacion.class);
        verify(notificacionRepository).save(registro.capture());
        assertEquals(EstadoNotificacion.ERROR, registro.getValue().getEstado());
        assertEquals("Resend respondió HTTP 503.", registro.getValue().getError());
    }

    @Test
    void registraErrorCuandoFaltaConfiguracionYContinua() {
        when(usuarioService.usuariosActivosPorRol(Rol.ANALISTA)).thenReturn(List.of());
        when(clienteResend.enviar(anyString(), anyString(), anyString()))
                .thenThrow(new IllegalStateException("Resend no está configurado."));

        notificacionService.notificarPostulacion(candidato());

        ArgumentCaptor<Notificacion> registro = ArgumentCaptor.forClass(Notificacion.class);
        verify(notificacionRepository).save(registro.capture());
        assertEquals(EstadoNotificacion.ERROR, registro.getValue().getEstado());
        assertEquals("Resend no está configurado.", registro.getValue().getError());
    }

    @Test
    void limitaElDetalleDeErrorAlMaximoDeLaColumna() {
        when(usuarioService.usuariosActivosPorRol(Rol.ANALISTA)).thenReturn(List.of());
        when(clienteResend.enviar(anyString(), anyString(), anyString()))
                .thenThrow(new IllegalStateException("x".repeat(1200)));

        notificacionService.notificarPostulacion(candidato());

        ArgumentCaptor<Notificacion> registro = ArgumentCaptor.forClass(Notificacion.class);
        verify(notificacionRepository).save(registro.capture());
        assertEquals(1000, registro.getValue().getError().length());
    }

    @Test
    void enviaUnRechazoRespetuosoAlPostulante() {
        when(clienteResend.enviar(anyString(), anyString(), anyString())).thenReturn("resend-3");

        notificacionService.notificarRechazo(candidato());

        ArgumentCaptor<String> cuerpo = ArgumentCaptor.forClass(String.class);
        verify(clienteResend).enviar(eq("postulante@example.test"),
                eq("Resultado de tu postulación en AquaFiles"), cuerpo.capture());
        assertTrue(cuerpo.getValue().contains("Agradecemos sinceramente tu inter"));
        assertTrue(cuerpo.getValue().contains("futuros procesos"));
        ArgumentCaptor<Notificacion> registro = ArgumentCaptor.forClass(Notificacion.class);
        verify(notificacionRepository).save(registro.capture());
        assertEquals(EventoNotificacion.POSTULACION_RECHAZADA, registro.getValue().getEvento());
        assertEquals(EstadoNotificacion.ENVIADO, registro.getValue().getEstado());
    }

    @Test
    void avisaAlPostulanteQueAvanzoAEntrevista() {
        when(clienteResend.enviar(anyString(), anyString(), anyString())).thenReturn("resend-4");

        notificacionService.notificarAvance(candidato());

        ArgumentCaptor<String> cuerpo = ArgumentCaptor.forClass(String.class);
        verify(clienteResend).enviar(eq("postulante@example.test"), anyString(), cuerpo.capture());
        assertTrue(cuerpo.getValue().contains("a la etapa de entrevista"));
        ArgumentCaptor<Notificacion> registro = ArgumentCaptor.forClass(Notificacion.class);
        verify(notificacionRepository).save(registro.capture());
        assertEquals(EventoNotificacion.AVANCE_PROCESO, registro.getValue().getEvento());
    }

    private Candidato candidato() {
        Candidato candidato = new Candidato();
        candidato.setNombre("Ana Postulante");
        candidato.setCorreo("postulante@example.test");
        candidato.setCargo("Técnico acuícola");
        return candidato;
    }
}
