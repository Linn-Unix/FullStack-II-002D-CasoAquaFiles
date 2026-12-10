package cl.aquachile.aquafiles.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

class ClienteResendTest {

    private static final String URL = "https://api.resend.test/emails";

    @Test
    void enviaCorreoConAutorizacionYDevuelveId() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer servidor = MockRestServiceServer.bindTo(builder).build();
        ClienteResend cliente = new ClienteResend(builder, URL, "clave-prueba",
                "AquaFiles <pruebas@example.test>", true);

        servidor.expect(requestTo(URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer clave-prueba"))
                .andExpect(content().json("""
                        {
                          "from": "AquaFiles <pruebas@example.test>",
                          "to": ["ana@example.test"],
                          "subject": "Postulación recibida",
                          "html": "<p>Recibimos tu postulación.</p>"
                        }
                        """))
                .andRespond(withSuccess("{\"id\":\"resend-123\"}", MediaType.APPLICATION_JSON));

        assertEquals("resend-123", cliente.enviar(
                "ana@example.test", "Postulación recibida", "<p>Recibimos tu postulación.</p>"));
        servidor.verify();
    }

    @Test
    void propagaRespuestasHttpDeErrorParaQueElServicioLasRegistre() {
        for (HttpStatus estado : new HttpStatus[] { HttpStatus.BAD_REQUEST, HttpStatus.INTERNAL_SERVER_ERROR }) {
            RestClient.Builder builder = RestClient.builder();
            MockRestServiceServer servidor = MockRestServiceServer.bindTo(builder).build();
            ClienteResend cliente = new ClienteResend(builder, URL, "clave-prueba",
                    "AquaFiles <pruebas@example.test>", true);
            servidor.expect(requestTo(URL))
                    .andRespond(withStatus(estado).contentType(MediaType.APPLICATION_JSON).body("{\"error\":\"fallo\"}"));

            assertThrows(RestClientResponseException.class,
                    () -> cliente.enviar("ana@example.test", "Asunto", "<p>Mensaje</p>"));
            servidor.verify();
        }
    }

    @Test
    void rechazaEnvioSinConfiguracionSinHacerLaSolicitud() {
        ClienteResend cliente = new ClienteResend(RestClient.builder(), URL, "", "", true);

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> cliente.enviar("ana@example.test", "Asunto", "<p>Mensaje</p>"));

        assertTrue(error.getMessage().contains("no está configurado"));
    }

    @Test
    void propagaFalloDeConexionParaQueElServicioLoRegistre() {
        ClienteResend cliente = new ClienteResend(RestClient.builder(),
                "http://127.0.0.1:1/emails", "clave-prueba", "AquaFiles <pruebas@example.test>", true);

        assertThrows(ResourceAccessException.class,
                () -> cliente.enviar("ana@example.test", "Asunto", "<p>Mensaje</p>"));
    }
}
