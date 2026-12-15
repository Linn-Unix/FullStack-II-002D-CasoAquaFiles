package cl.aquachile.aquafiles.almacenamiento;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import cl.aquachile.aquafiles.exception.AlmacenamientoException;
import cl.aquachile.aquafiles.exception.DatoInvalidoException;
import cl.aquachile.aquafiles.exception.RecursoNoEncontradoException;

// Guarda cada archivo en una carpeta real: ARCHIVOS_DIRECTORIO/nombre-del-postulante-ID/uuid.ext
// Es el modo por defecto. En un servidor sin disco persistente (Render gratis) los archivos se pierden.
@Component
@ConditionalOnProperty(name = "app.archivos.almacenamiento", havingValue = "disco", matchIfMissing = true)
public class AlmacenamientoDisco implements AlmacenamientoArchivos {

    private final Path directorio;

    public AlmacenamientoDisco(@Value("${app.archivos.directorio:uploads}") String directorio) {
        this.directorio = Path.of(directorio).toAbsolutePath().normalize();
    }

    @Override
    public void guardar(String ruta, byte[] contenido) {
        Path destino = resolver(ruta);
        try {
            Files.createDirectories(destino.getParent());
            Path temporal = Files.createTempFile(destino.getParent(), "subida-", ".tmp");
            Files.write(temporal, contenido);
            Files.move(temporal, destino, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException error) {
            throw new AlmacenamientoException("No se pudo guardar el archivo.", error);
        }
    }

    @Override
    public byte[] leer(String ruta) {
        Path origen = resolver(ruta);
        if (!Files.isReadable(origen)) {
            throw new RecursoNoEncontradoException("El archivo solicitado no está disponible.");
        }
        try {
            return Files.readAllBytes(origen);
        } catch (IOException error) {
            throw new AlmacenamientoException("No se pudo leer el archivo.", error);
        }
    }

    @Override
    public void eliminar(String ruta) {
        try {
            Files.deleteIfExists(resolver(ruta));
        } catch (IOException error) {
            throw new AlmacenamientoException("No se pudo eliminar el archivo.", error);
        }
    }

    @Override
    public String descripcion() {
        return "disco (" + directorio + ")";
    }

    // Evita que una ruta guardada salga del directorio de archivos (ej. "../../etc").
    Path resolver(String ruta) {
        Path resultado = directorio.resolve(ruta).normalize();
        if (!resultado.startsWith(directorio)) {
            throw new DatoInvalidoException("La ruta del archivo no es válida.");
        }
        return resultado;
    }
}
