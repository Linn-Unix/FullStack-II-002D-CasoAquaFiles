package cl.aquachile.aquafiles.integracion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import cl.aquachile.aquafiles.almacenamiento.AlmacenamientoArchivos;
import cl.aquachile.aquafiles.almacenamiento.AlmacenamientoBaseDatos;
import cl.aquachile.aquafiles.almacenamiento.ContenidoArchivoRepository;

// Mismo flujo de la carpeta del postulante, pero con ARCHIVOS_ALMACENAMIENTO=base-datos:
// el CV debe quedar en la tabla contenido_archivos y no en el disco del servidor.
@SpringBootTest(properties = {
        "app.archivos.almacenamiento=base-datos",
        "app.archivos.directorio=target/uploads-no-usar"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AlmacenamientoBaseDatosIntegracionTest {

    private static final String API = "/api/v1";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Autowired
    private AlmacenamientoArchivos almacenamiento;

    @Autowired
    private ContenidoArchivoRepository contenidos;

    @Test
    void elCvQuedaEnLaBaseDeDatosConLaRutaDeSuCarpeta() throws Exception {
        assertThat(almacenamiento).isInstanceOf(AlmacenamientoBaseDatos.class);

        JsonNode ofertas = json.readTree(mvc.perform(get(API + "/portal/ofertas"))
                .andReturn().getResponse().getContentAsString());
        long ofertaId = ofertas.get(0).get("id").asLong();
        JsonNode postulacion = json.readTree(mvc.perform(post(API + "/postulaciones").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Fernanda Leiva","rut":"16.789.012-1","correo":"fernanda@correo.cl","telefono":"+56 9 1111 2222",
                                 "cargo":"Cargo","familia":"Familia","ubicacion":"Ubicación","centroCosto":"Cultivo y engorda","ofertaId":%d}
                                """.formatted(ofertaId)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        long candidatoId = postulacion.get("id").asLong();

        byte[] pdf = "%PDF-1.4 cv de prueba".getBytes();
        mvc.perform(multipart(API + "/postulaciones/" + candidatoId + "/cv")
                        .file(new MockMultipartFile("archivo", "cv_fernanda.pdf", "application/pdf", pdf)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.carpeta").value("fernanda-leiva-" + candidatoId));

        // El contenido está en la base, bajo "carpeta/uuid.pdf", y no se creó nada en disco.
        assertThat(contenidos.findAll()).anySatisfy(contenido ->
                assertThat(contenido.getRuta()).startsWith("fernanda-leiva-" + candidatoId + "/"));
        assertThat(Files.exists(Path.of("target/uploads-no-usar"))).isFalse();

        // Se descarga igual que con disco, y al eliminarlo también se borra de la base.
        String analista = json.readTree(mvc.perform(post(API + "/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"usuario\":\"analista\",\"clave\":\"aqua123\"}")).andReturn().getResponse().getContentAsString())
                .get("token").asText();
        JsonNode archivos = json.readTree(mvc.perform(get(API + "/candidatos/" + candidatoId + "/archivos")
                .header("Authorization", "Bearer " + analista)).andReturn().getResponse().getContentAsString());
        long archivoId = archivos.get(0).get("id").asLong();
        mvc.perform(get(API + "/archivos/" + archivoId + "/descargar").header("Authorization", "Bearer " + analista))
                .andExpect(status().isOk())
                .andExpect(content().bytes(pdf));

        long antes = contenidos.count();
        mvc.perform(delete(API + "/archivos/" + archivoId).header("Authorization", "Bearer " + analista))
                .andExpect(status().is2xxSuccessful());
        assertThat(contenidos.count()).isEqualTo(antes - 1);
    }
}
