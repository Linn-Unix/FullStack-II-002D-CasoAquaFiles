package cl.aquachile.aquafiles.almacenamiento;

// Dónde se guardan los bytes de los CV, informes y anotaciones.
// La "ruta" siempre es "carpeta-del-postulante/uuid.ext": la carpeta existe en ambos modos.
//  - disco: carpetas reales dentro de ARCHIVOS_DIRECTORIO (desarrollo local).
//  - base-datos: el contenido va a MySQL, que es persistente (despliegue en Render + Aiven).
public interface AlmacenamientoArchivos {

    void guardar(String ruta, byte[] contenido);

    // Lanza RecursoNoEncontradoException si el archivo no existe.
    byte[] leer(String ruta);

    void eliminar(String ruta);

    // Texto corto para el log de arranque, por ejemplo "disco (/app/uploads)".
    String descripcion();
}
