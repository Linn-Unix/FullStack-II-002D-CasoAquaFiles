package cl.aquachile.aquafiles.almacenamiento;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import cl.aquachile.aquafiles.exception.DatoInvalidoException;
import cl.aquachile.aquafiles.exception.RecursoNoEncontradoException;

class AlmacenamientoDiscoTest {

    @TempDir
    Path directorio;

    @Test
    void guardaLeeYEliminaDentroDeLaCarpetaDelPostulante() throws Exception {
        AlmacenamientoDisco disco = new AlmacenamientoDisco(directorio.toString());

        disco.guardar("maria-nunez-4/cv.pdf", "contenido".getBytes());

        assertThat(Files.readString(directorio.resolve("maria-nunez-4/cv.pdf"))).isEqualTo("contenido");
        assertThat(disco.leer("maria-nunez-4/cv.pdf")).isEqualTo("contenido".getBytes());
        assertThat(disco.descripcion()).startsWith("disco");

        disco.eliminar("maria-nunez-4/cv.pdf");
        assertThat(Files.exists(directorio.resolve("maria-nunez-4/cv.pdf"))).isFalse();
        assertThatThrownBy(() -> disco.leer("maria-nunez-4/cv.pdf")).isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    void noPermiteRutasFueraDelDirectorio() {
        AlmacenamientoDisco disco = new AlmacenamientoDisco(directorio.toString());
        assertThatThrownBy(() -> disco.guardar("../fuera.pdf", new byte[] {1}))
                .isInstanceOf(DatoInvalidoException.class);
        assertThatThrownBy(() -> disco.leer("../../etc/passwd")).isInstanceOf(DatoInvalidoException.class);
    }
}
