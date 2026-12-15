package cl.aquachile.aquafiles.almacenamiento;

import java.time.LocalDateTime;

import jakarta.persistence.Basic;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

// Bytes de un archivo guardado en la base de datos. La clave es la misma ruta lógica
// "carpeta-del-postulante/uuid.ext" que registra la tabla archivos.
@Entity
@Table(name = "contenido_archivos")
public class ContenidoArchivo {

    @Id
    @Column(length = 255)
    private String ruta;

    @Lob
    @Basic(fetch = FetchType.LAZY)
    @Column(nullable = false, columnDefinition = "LONGBLOB")
    private byte[] contenido;

    @Column(nullable = false)
    private long tamano;

    @Column(name = "fecha_carga", nullable = false)
    private LocalDateTime fechaCarga;

    protected ContenidoArchivo() {
    }

    public ContenidoArchivo(String ruta, byte[] contenido) {
        this.ruta = ruta;
        this.contenido = contenido;
        this.tamano = contenido.length;
    }

    @PrePersist
    void alCrear() {
        fechaCarga = LocalDateTime.now();
    }

    public String getRuta() { return ruta; }
    public byte[] getContenido() { return contenido; }
    public long getTamano() { return tamano; }
}
