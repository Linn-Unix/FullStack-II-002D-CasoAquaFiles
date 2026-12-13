package cl.aquachile.aquafiles.almacenamiento;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import cl.aquachile.aquafiles.exception.RecursoNoEncontradoException;

// Guarda el contenido en MySQL (tabla contenido_archivos). Se activa con ARCHIVOS_ALMACENAMIENTO=base-datos.
// Sirve para desplegar en servicios sin disco persistente: si Render reinicia o redespliega,
// los CV siguen en la base de datos administrada (Aiven), que sí persiste y tiene respaldos.
// Se guarda dentro de la misma transacción que el registro en "archivos": o quedan ambos o ninguno.
@Component
@ConditionalOnProperty(name = "app.archivos.almacenamiento", havingValue = "base-datos")
public class AlmacenamientoBaseDatos implements AlmacenamientoArchivos {

    private final ContenidoArchivoRepository repositorio;

    public AlmacenamientoBaseDatos(ContenidoArchivoRepository repositorio) {
        this.repositorio = repositorio;
    }

    @Override
    @Transactional
    public void guardar(String ruta, byte[] contenido) {
        repositorio.save(new ContenidoArchivo(ruta, contenido));
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] leer(String ruta) {
        return repositorio.findById(ruta)
                .map(ContenidoArchivo::getContenido)
                .orElseThrow(() -> new RecursoNoEncontradoException("El archivo solicitado no está disponible."));
    }

    @Override
    @Transactional
    public void eliminar(String ruta) {
        repositorio.deleteById(ruta);
    }

    @Override
    public String descripcion() {
        return "base de datos (tabla contenido_archivos)";
    }
}
