package cl.aquachile.aquafiles.service;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import com.fasterxml.jackson.databind.JsonNode;

@Component
public class ClienteResend {

    private final RestClient restClient;
    private final String url;
    private final String clave;
    private final String remitente;

    @Autowired
    public ClienteResend(RestClient.Builder builder,
                        @Value("${app.resend.url}") String url,
                        @Value("${app.resend.clave:}") String clave,
                        @Value("${app.resend.remitente:}") String remitente) {
        this(builder, url, clave, remitente, true);
    }

    ClienteResend(RestClient.Builder builder, String url, String clave, String remitente, boolean preparado) {
        this.restClient = builder.build();
        this.url = url;
        this.clave = clave;
        this.remitente = remitente;
    }

    public boolean configurado() {
        return clave != null && !clave.isBlank()
                && remitente != null && !remitente.isBlank();
    }

    public String enviar(String destinatario, String asunto, String html) {
        if (!configurado()) {
            throw new IllegalStateException("Resend no está configurado.");
        }

        Map<String, Object> cuerpo = Map.of(
                "from", remitente,
                "to", List.of(destinatario),
                "subject", asunto,
                "html", html);

        JsonNode respuesta = restClient.post()
                .uri(url)
                .header("Authorization", "Bearer " + clave)
                .contentType(MediaType.APPLICATION_JSON)
                .body(cuerpo)
                .retrieve()
                .body(JsonNode.class);

        JsonNode id = respuesta == null ? null : respuesta.get("id");
        if (id == null || id.isNull() || id.asText().isBlank()) {
            throw new IllegalStateException("Resend respondió sin un identificador de correo.");
        }
        return id.asText();
    }
}
