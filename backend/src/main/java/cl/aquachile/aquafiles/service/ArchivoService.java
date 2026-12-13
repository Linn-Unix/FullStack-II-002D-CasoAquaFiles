package cl.aquachile.aquafiles.service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.text.Normalizer;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import cl.aquachile.aquafiles.dto.ArchivoResponse;
import cl.aquachile.aquafiles.entity.Archivo;
import cl.aquachile.aquafiles.entity.Candidato;
import cl.aquachile.aquafiles.entity.CategoriaArchivo;
import cl.aquachile.aquafiles.exception.AlmacenamientoException;
import cl.aquachile.aquafiles.exception.DatoInvalidoException;
import cl.aquachile.aquafiles.exception.RecursoNoEncontradoException;
import cl.aquachile.aquafiles.exception.ReglaNegocioException;
import cl.aquachile.aquafiles.repository.ArchivoRepository;

@Service
@Transactional(readOnly = true)
public class ArchivoService {

    private static final Logger LOGGER = LoggerFactory.getLogger(ArchivoService.class);
    private static final long TAMANO_MAXIMO = 5 * 1024 * 1024;
    private static final Set<String> EXTENSIONES_PERMITIDAS = Set.of("pdf", "doc", "docx");
    private static final Set<String> EXTENSIONES_ANOTACIONES = Set.of("pdf", "docx", "txt");

    private final ArchivoRepository archivoRepository;
    private final CandidatoService candidatoService;
    private final UsuarioService usuarioService;
    private final Path directorio;

    public ArchivoService(ArchivoRepository archivoRepository,
                          CandidatoService candidatoService,
                          UsuarioService usuarioService,
                          @Value("${app.archivos.directorio}") String directorio) {
        this.archivoRepository = archivoRepository;
        this.candidatoService = candidatoService;
        this.usuarioService = usuarioService;
        this.directorio = Path.of(directorio).toAbsolutePath().normalize();
    }

    @Transactional
    public ArchivoResponse guardarCv(Long candidatoId, MultipartFile archivo) {
        Candidato candidato = candidatoService.buscarEntidad(candidatoId);
        // La subida del CV es pública (la hace el postulante sin sesión), por eso solo se permite
        // una vez: así nadie puede reemplazar el CV de otra persona.
        if (archivoRepository.existsByCandidatoIdAndCategoria(candidatoId, CategoriaArchivo.CV)) {
            throw new ReglaNegocioException("Esta postulación ya tiene un CV adjunto.");
        }
        return ArchivoResponse.desde(guardarEntidad(candidato, archivo, CategoriaArchivo.CV));
    }

    @Transactional
    public ArchivoResponse guardarAnotaciones(Long candidatoId, MultipartFile archivo, boolean autorizado) {
        if (!autorizado) {
            throw new DatoInvalidoException("Debes registrar la autorización del candidato antes de subir anotaciones.");
        }
        Candidato candidato = candidatoService.buscarEntidad(candidatoId);
        validarEvaluadorAsignado(candidato, SecurityContextHolder.getContext().getAuthentication());
        return ArchivoResponse.desde(guardarEntidad(candidato, archivo, CategoriaArchivo.ANOTACIONES, true));
    }

    @Transactional
    public Archivo guardarEntidad(Candidato candidato, MultipartFile archivo, CategoriaArchivo categoria) {
        return guardarEntidad(candidato, archivo, categoria, false);
    }

    private Archivo guardarEntidad(Candidato candidato, MultipartFile archivo,
                                   CategoriaArchivo categoria, boolean autorizacionRegistrada) {
        validarArchivo(archivo, categoria);
        String extension = extensionDe(archivo.getOriginalFilename());
        // Cada postulante tiene su propia carpeta: "nombre-del-postulante-ID".
        // Dentro, el archivo se guarda con un nombre aleatorio para que nunca se repita.
        String nombreAlmacenado = carpetaDe(candidato) + "/" + UUID.randomUUID() + "." + extension;
        Path destino = resolver(nombreAlmacenado);

        try {
            Files.createDirectories(destino.getParent());
            try (InputStream contenido = archivo.getInputStream()) {
                Files.copy(contenido, destino, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException error) {
            throw new AlmacenamientoException("No se pudo guardar el archivo.", error);
        }

        Archivo entidad = new Archivo();
        entidad.setCandidato(candidato);
        entidad.setNombreOriginal(nombreSeguro(archivo.getOriginalFilename()));
        entidad.setNombreAlmacenado(nombreAlmacenado);
        entidad.setTipoContenido(tipoContenido(archivo.getContentType()));
        entidad.setExtension(extension);
        entidad.setTamano(archivo.getSize());
        entidad.setCategoria(categoria);
        entidad.setFechaCarga(LocalDateTime.now());
        entidad.setAutorizacionRegistrada(autorizacionRegistrada);

        try {
            return archivoRepository.save(entidad);
        } catch (RuntimeException error) {
            borrarFisico(destino);
            throw error;
        }
    }

    public List<ArchivoResponse> listar(Long candidatoId) {
        candidatoService.buscarEntidad(candidatoId);
        return archivoRepository.findByCandidatoIdOrderByFechaCargaDesc(candidatoId)
                .stream()
                .map(ArchivoResponse::desde)
                .toList();
    }

    public ArchivoDescarga descargar(Long archivoId) {
        Archivo archivo = buscarArchivo(archivoId);
        if (archivo.getCategoria() == CategoriaArchivo.ANOTACIONES) {
            validarPermisoDescarga(archivo);
        }
        Path ruta = resolver(archivo.getNombreAlmacenado());
        try {
            Resource recurso = new UrlResource(ruta.toUri());
            if (!recurso.exists() || !recurso.isReadable()) {
                throw new RecursoNoEncontradoException("El archivo solicitado no está disponible.");
            }
            return new ArchivoDescarga(recurso, archivo.getNombreOriginal(), archivo.getTipoContenido());
        } catch (IOException error) {
            throw new AlmacenamientoException("No se pudo leer el archivo.", error);
        }
    }

    // Texto del CV en PDF (para el apoyo de IA). Si no hay CV o no es PDF, devuelve "".
    public String textoDelCv(Candidato candidato) {
        if (candidato.getId() == null) {
            return "";
        }
        return archivoRepository.findByCandidatoIdOrderByFechaCargaDesc(candidato.getId()).stream()
                .filter(archivo -> archivo.getCategoria() == CategoriaArchivo.CV && "pdf".equals(archivo.getExtension()))
                .findFirst()
                .map(archivo -> leerPdf(resolver(archivo.getNombreAlmacenado())))
                .orElse("");
    }

    private String leerPdf(Path ruta) {
        try (PDDocument documento = Loader.loadPDF(ruta.toFile())) {
            return new PDFTextStripper().getText(documento);
        } catch (IOException error) {
            LOGGER.warn("No se pudo leer el texto del CV {}", ruta, error);
            return "";
        }
    }

    @Transactional
    public void eliminar(Long archivoId) {
        Archivo archivo = buscarArchivo(archivoId);
        Path ruta = resolver(archivo.getNombreAlmacenado());
        try {
            Files.deleteIfExists(ruta);
            archivoRepository.delete(archivo);
        } catch (IOException error) {
            throw new AlmacenamientoException("No se pudo eliminar el archivo.", error);
        }
    }

    private Archivo buscarArchivo(Long archivoId) {
        return archivoRepository.findById(archivoId)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe el archivo con id " + archivoId + "."));
    }

    private void validarEvaluadorAsignado(Candidato candidato, Authentication autenticacion) {
        if (autenticacion == null || !autenticacion.getAuthorities().stream()
                .anyMatch(autoridad -> "ROLE_EVALUADOR".equals(autoridad.getAuthority()))
                || !esEvaluadorAsignado(candidato, autenticacion)) {
            throw new AccessDeniedException("Solo el evaluador asignado puede subir anotaciones.");
        }
    }

    private void validarPermisoDescarga(Archivo archivo) {
        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacion != null && autenticacion.getAuthorities().stream()
                .anyMatch(autoridad -> "ROLE_ANALISTA".equals(autoridad.getAuthority()))) {
            return;
        }
        if (!esEvaluadorAsignado(archivo.getCandidato(), autenticacion)) {
            throw new AccessDeniedException("No tienes permiso para descargar estas anotaciones.");
        }
    }

    private boolean esEvaluadorAsignado(Candidato candidato, Authentication autenticacion) {
        if (autenticacion == null || !autenticacion.getAuthorities().stream()
                .anyMatch(autoridad -> "ROLE_EVALUADOR".equals(autoridad.getAuthority()))) {
            return false;
        }
        return usuarioService.buscarPorUsuario(autenticacion.getName())
                .filter(usuario -> usuario.isActivo()
                        && Objects.equals(usuario.getNombre(), candidato.getResponsable()))
                .isPresent();
    }

    // Ej: "Tomás Fuentes" con id 12 → "tomas-fuentes-12".
    static String carpetaDe(Candidato candidato) {
        String nombre = candidato.getNombre() == null ? "" : candidato.getNombre();
        String sinTildes = Normalizer.normalize(nombre, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        String carpeta = sinTildes.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
        if (carpeta.isEmpty()) {
            carpeta = "postulante";
        }
        if (carpeta.length() > 50) {
            carpeta = carpeta.substring(0, 50).replaceAll("-$", "");
        }
        String identificador = candidato.getId() == null
                ? UUID.randomUUID().toString().substring(0, 8)
                : candidato.getId().toString();
        return carpeta + "-" + identificador;
    }

    // Evita que una ruta guardada salga del directorio de archivos (ej. "../../etc").
    private Path resolver(String nombreAlmacenado) {
        Path ruta = directorio.resolve(nombreAlmacenado).normalize();
        if (!ruta.startsWith(directorio)) {
            throw new DatoInvalidoException("La ruta del archivo no es válida.");
        }
        return ruta;
    }

    private void validarArchivo(MultipartFile archivo, CategoriaArchivo categoria) {
        if (archivo == null || archivo.isEmpty()) {
            throw new DatoInvalidoException("Debes adjuntar un archivo.");
        }
        if (archivo.getSize() > TAMANO_MAXIMO) {
            throw new DatoInvalidoException("El archivo no puede pesar más de 5 MB.");
        }
        Set<String> extensionesPermitidas = categoria == CategoriaArchivo.ANOTACIONES
                ? EXTENSIONES_ANOTACIONES
                : EXTENSIONES_PERMITIDAS;
        if (!extensionesPermitidas.contains(extensionDe(archivo.getOriginalFilename()))) {
            String mensaje = categoria == CategoriaArchivo.ANOTACIONES
                    ? "El archivo debe ser PDF, DOCX o TXT."
                    : "El archivo debe ser PDF o Word (.pdf, .doc, .docx).";
            throw new DatoInvalidoException(mensaje);
        }
    }

    private String extensionDe(String nombre) {
        if (nombre == null || !nombre.contains(".")) {
            throw new DatoInvalidoException("El archivo debe tener una extensión válida.");
        }
        return nombre.substring(nombre.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
    }

    // Deja solo el nombre del archivo, sin carpetas ("C:\\x\\cv.pdf" o "../cv.pdf" → "cv.pdf").
    // Se hace con texto y no con Path.of(): en un servidor sin UTF-8, Path.of() falla con tildes o ñ.
    // Este nombre solo se guarda para mostrarlo; en el disco el archivo se guarda con un UUID.
    static String nombreSeguro(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            return "archivo";
        }
        String soloNombre = nombre.substring(Math.max(nombre.lastIndexOf('/'), nombre.lastIndexOf('\\')) + 1).trim();
        return soloNombre.isEmpty() ? "archivo" : soloNombre;
    }

    private String tipoContenido(String tipo) {
        return tipo == null || tipo.isBlank() ? "application/octet-stream" : tipo;
    }

    private void borrarFisico(Path ruta) {
        try {
            Files.deleteIfExists(ruta);
        } catch (IOException error) {
            LOGGER.warn("No se pudo limpiar el archivo temporal {}", ruta, error);
        }
    }

    public record ArchivoDescarga(Resource recurso, String nombre, String tipoContenido) {
    }
}
