-- Contenido de los archivos cuando ARCHIVOS_ALMACENAMIENTO=base-datos (despliegue sin disco persistente).
-- La clave es la misma ruta lógica que guarda archivos.nombre_almacenado: "carpeta-del-postulante/uuid.ext".
CREATE TABLE contenido_archivos (
    ruta        VARCHAR(255) NOT NULL PRIMARY KEY,
    contenido   LONGBLOB     NOT NULL,
    tamano      BIGINT       NOT NULL,
    fecha_carga TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);
