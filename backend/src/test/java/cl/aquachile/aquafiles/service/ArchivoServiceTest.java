package cl.aquachile.aquafiles.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import cl.aquachile.aquafiles.almacenamiento.AlmacenamientoDisco;
import cl.aquachile.aquafiles.dto.ArchivoResponse;
import cl.aquachile.aquafiles.entity.Archivo;
import cl.aquachile.aquafiles.entity.Candidato;
import cl.aquachile.aquafiles.entity.CategoriaArchivo;
import cl.aquachile.aquafiles.entity.EstadoCandidato;
import cl.aquachile.aquafiles.entity.Rol;
import cl.aquachile.aquafiles.entity.Usuario;
import cl.aquachile.aquafiles.exception.DatoInvalidoException;
import cl.aquachile.aquafiles.exception.ReglaNegocioException;
import cl.aquachile.aquafiles.repository.ArchivoRepository;
import cl.aquachile.aquafiles.service.UsuarioService;

@ExtendWith(MockitoExtension.class)
class ArchivoServiceTest {

    @Mock
    private ArchivoRepository archivoRepository;

    @Mock
    private CandidatoService candidatoService;

    @Mock
    private UsuarioService usuarioService;

    private Path directorio;
    private ArchivoService archivoService;

    @BeforeEach
    void setUp() throws Exception {
        directorio = Files.createTempDirectory("aquafiles-test-");
        archivoService = new ArchivoService(
                archivoRepository, candidatoService, usuarioService, new AlmacenamientoDisco(directorio.toString()));
    }

    @AfterEach
    void tearDown() throws Exception {
        SecurityContextHolder.clearContext();
        try (var archivos = Files.walk(directorio)) {
            archivos.sorted((a, b) -> b.compareTo(a)).forEach(ruta -> {
                try {
                    Files.deleteIfExists(ruta);
                } catch (Exception error) {
                    throw new IllegalStateException(error);
                }
            });
        }
    }

    @Test
    void guardaCvYDevuelveSusMetadatos() throws Exception {
        Candidato candidato = candidato();
        MockMultipartFile cv = new MockMultipartFile(
                "archivo", "curriculum.pdf", "application/pdf", "contenido".getBytes());
        when(candidatoService.buscarEntidad(7L)).thenReturn(candidato);
        when(archivoRepository.save(org.mockito.ArgumentMatchers.any()))
                .thenAnswer(invocacion -> invocacion.getArgument(0));

        ArchivoResponse respuesta = archivoService.guardarCv(7L, cv);

        assertEquals("curriculum.pdf", respuesta.nombreOriginal());
        assertEquals("pdf", respuesta.extension());
        assertEquals("CV", respuesta.categoria());
        // El CV queda dentro de la carpeta del postulante.
        assertTrue(respuesta.carpeta().startsWith("tomas-fuentes-"));
        try (var carpetas = Files.list(directorio)) {
            Path carpeta = carpetas.findFirst().orElseThrow();
            assertEquals(respuesta.carpeta(), carpeta.getFileName().toString());
            try (var archivos = Files.list(carpeta)) {
                assertEquals(1, archivos.count());
            }
        }
        verify(archivoRepository).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void aceptaNombresConTildesYEnie() throws Exception {
        when(candidatoService.buscarEntidad(7L)).thenReturn(candidato());
        when(archivoRepository.save(org.mockito.ArgumentMatchers.any()))
                .thenAnswer(invocacion -> invocacion.getArgument(0));

        ArchivoResponse respuesta = archivoService.guardarCv(7L, new MockMultipartFile(
                "archivo", "cv_matías_núñez.pdf", "application/pdf", "contenido".getBytes()));

        assertEquals("cv_matías_núñez.pdf", respuesta.nombreOriginal());
    }

    @Test
    void elNombreOriginalNoConservaCarpetas() {
        assertEquals("cv.pdf", ArchivoService.nombreSeguro("C:\\Users\\ana\\cv.pdf"));
        assertEquals("cv.pdf", ArchivoService.nombreSeguro("../../cv.pdf"));
        assertEquals("archivo", ArchivoService.nombreSeguro(null));
        assertEquals("archivo", ArchivoService.nombreSeguro("carpeta/"));
    }

    @Test
    void rechazaExtensionesNoPermitidas() {
        MockMultipartFile archivo = new MockMultipartFile(
                "archivo", "curriculum.exe", "application/octet-stream", "contenido".getBytes());

        assertThrows(DatoInvalidoException.class, () -> archivoService.guardarCv(7L, archivo));
    }

    @Test
    void rechazaArchivosMayoresA5Mb() {
        byte[] contenido = new byte[5 * 1024 * 1024 + 1];
        MockMultipartFile archivo = new MockMultipartFile(
                "archivo", "curriculum.pdf", "application/pdf", contenido);

        assertThrows(DatoInvalidoException.class, () -> archivoService.guardarCv(7L, archivo));
    }

    @Test
    void noPermiteSubirUnSegundoCv() {
        when(candidatoService.buscarEntidad(7L)).thenReturn(candidato());
        when(archivoRepository.existsByCandidatoIdAndCategoria(7L, CategoriaArchivo.CV)).thenReturn(true);
        MockMultipartFile cv = new MockMultipartFile(
                "archivo", "otro.pdf", "application/pdf", "contenido".getBytes());

        assertThrows(ReglaNegocioException.class, () -> archivoService.guardarCv(7L, cv));
    }

    @Test
    void noPermiteSubirAnotacionesSinAutorizacion() {
        MockMultipartFile archivo = new MockMultipartFile(
                "archivo", "entrevista.txt", "text/plain", "transcripción".getBytes());

        assertThrows(DatoInvalidoException.class,
                () -> archivoService.guardarAnotaciones(7L, archivo, false));
    }

    @Test
    void guardaAnotacionesTxtEnLaCarpetaYRegistraLaAutorizacion() {
        Candidato candidato = candidato();
        candidato.setResponsable("Luis Herrera");
        when(candidatoService.buscarEntidad(7L)).thenReturn(candidato);
        when(usuarioService.buscarPorUsuario("evaluador"))
                .thenReturn(Optional.of(new Usuario(
                        "evaluador", "Luis Herrera", "luis@aquachile.cl", "hash", Rol.EVALUADOR)));
        org.mockito.ArgumentCaptor<Archivo> guardado = org.mockito.ArgumentCaptor.forClass(Archivo.class);
        when(archivoRepository.save(guardado.capture())).thenAnswer(invocacion -> invocacion.getArgument(0));
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                "evaluador", null, List.of(new SimpleGrantedAuthority("ROLE_EVALUADOR"))));

        ArchivoResponse respuesta = archivoService.guardarAnotaciones(7L, new MockMultipartFile(
                "archivo", "transcripcion.txt", "text/plain", "transcripción".getBytes()), true);

        assertEquals("ANOTACIONES", respuesta.categoria());
        assertTrue(respuesta.autorizacionRegistrada());
        assertEquals("txt", respuesta.extension());
        assertTrue(respuesta.carpeta().startsWith("tomas-fuentes-"));
        assertTrue(guardado.getValue().isAutorizacionRegistrada());
    }

    @Test
    void rechazaExtensionNoPermitidaParaAnotaciones() {
        Candidato candidato = candidato();
        candidato.setResponsable("Luis Herrera");
        when(candidatoService.buscarEntidad(7L)).thenReturn(candidato);
        when(usuarioService.buscarPorUsuario("evaluador"))
                .thenReturn(Optional.of(new Usuario(
                        "evaluador", "Luis Herrera", "luis@aquachile.cl", "hash", Rol.EVALUADOR)));
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                "evaluador", null, List.of(new SimpleGrantedAuthority("ROLE_EVALUADOR"))));

        assertThrows(DatoInvalidoException.class, () -> archivoService.guardarAnotaciones(
                7L, new MockMultipartFile("archivo", "transcripcion.doc", "application/msword", "texto".getBytes()), true));
    }

    @Test
    void armaElNombreDeLaCarpetaSinTildesNiEspacios() {
        Candidato candidato = candidato();
        candidato.setNombre("  María José Ñúñez-Pérez ");
        assertTrue(ArchivoService.carpetaDe(candidato).matches("maria-jose-nunez-perez-[0-9a-f]{8}"));

        candidato.setNombre("!!!");
        assertTrue(ArchivoService.carpetaDe(candidato).startsWith("postulante-"));
    }

    @Test
    void descargaYEliminaElArchivoGuardado() throws Exception {
        Candidato candidato = candidato();
        when(candidatoService.buscarEntidad(7L)).thenReturn(candidato);
        org.mockito.ArgumentCaptor<Archivo> guardado = org.mockito.ArgumentCaptor.forClass(Archivo.class);
        when(archivoRepository.save(guardado.capture())).thenAnswer(invocacion -> invocacion.getArgument(0));
        archivoService.guardarCv(7L, new MockMultipartFile(
                "archivo", "cv.pdf", "application/pdf", "hola".getBytes()));
        when(archivoRepository.findById(1L)).thenReturn(java.util.Optional.of(guardado.getValue()));

        ArchivoService.ArchivoDescarga descarga = archivoService.descargar(1L);
        assertEquals("cv.pdf", descarga.nombre());
        try (var contenido = descarga.recurso().getInputStream()) {
            assertEquals("hola", new String(contenido.readAllBytes()));
        }

        archivoService.eliminar(1L);
        verify(archivoRepository).delete(guardado.getValue());
        assertTrue(Files.notExists(directorio.resolve(guardado.getValue().getNombreAlmacenado())));
    }

    @Test
    void leeElTextoDelCvEnPdf() throws Exception {
        Candidato candidato = candidato();
        when(candidatoService.buscarEntidad(7L)).thenReturn(candidato);
        org.mockito.ArgumentCaptor<Archivo> guardado = org.mockito.ArgumentCaptor.forClass(Archivo.class);
        when(archivoRepository.save(guardado.capture())).thenAnswer(invocacion -> invocacion.getArgument(0));
        archivoService.guardarCv(7L, new MockMultipartFile("archivo", "cv.pdf", "application/pdf",
                pdfCon("Experiencia en centros de cultivo")));

        org.springframework.test.util.ReflectionTestUtils.setField(candidato, "id", 7L);
        when(archivoRepository.findByCandidatoIdOrderByFechaCargaDesc(7L)).thenReturn(java.util.List.of(guardado.getValue()));

        assertTrue(archivoService.textoDelCv(candidato).contains("Experiencia en centros de cultivo"));
    }

    @Test
    void sinCvEnPdfNoHayTexto() {
        Candidato candidato = candidato();
        assertEquals("", archivoService.textoDelCv(candidato));

        org.springframework.test.util.ReflectionTestUtils.setField(candidato, "id", 8L);
        Archivo word = new Archivo();
        word.setCategoria(CategoriaArchivo.CV);
        word.setExtension("docx");
        when(archivoRepository.findByCandidatoIdOrderByFechaCargaDesc(8L)).thenReturn(java.util.List.of(word));
        assertEquals("", archivoService.textoDelCv(candidato));
    }

    // Crea un PDF de una página con el texto indicado (para no depender de archivos externos).
    private byte[] pdfCon(String texto) throws Exception {
        try (org.apache.pdfbox.pdmodel.PDDocument documento = new org.apache.pdfbox.pdmodel.PDDocument()) {
            org.apache.pdfbox.pdmodel.PDPage pagina = new org.apache.pdfbox.pdmodel.PDPage();
            documento.addPage(pagina);
            try (org.apache.pdfbox.pdmodel.PDPageContentStream contenido =
                         new org.apache.pdfbox.pdmodel.PDPageContentStream(documento, pagina)) {
                contenido.beginText();
                contenido.setFont(new org.apache.pdfbox.pdmodel.font.PDType1Font(
                        org.apache.pdfbox.pdmodel.font.Standard14Fonts.FontName.HELVETICA), 12);
                contenido.newLineAtOffset(50, 700);
                contenido.showText(texto);
                contenido.endText();
            }
            java.io.ByteArrayOutputStream salida = new java.io.ByteArrayOutputStream();
            documento.save(salida);
            return salida.toByteArray();
        }
    }

    private Candidato candidato() {
        Candidato candidato = new Candidato();
        candidato.setNombre("Tomás Fuentes");
        candidato.setEstado(EstadoCandidato.REVISION);
        return candidato;
    }
}
