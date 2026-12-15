package cl.aquachile.aquafiles.almacenamiento;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import cl.aquachile.aquafiles.exception.RecursoNoEncontradoException;

class AlmacenamientoBaseDatosTest {

    private final ContenidoArchivoRepository repositorio = mock(ContenidoArchivoRepository.class);
    private final AlmacenamientoBaseDatos baseDatos = new AlmacenamientoBaseDatos(repositorio);

    @Test
    void guardaElContenidoConLaRutaDeLaCarpetaComoClave() {
        baseDatos.guardar("maria-nunez-4/cv.pdf", "contenido".getBytes());

        ArgumentCaptor<ContenidoArchivo> guardado = ArgumentCaptor.forClass(ContenidoArchivo.class);
        verify(repositorio).save(guardado.capture());
        assertThat(guardado.getValue().getRuta()).isEqualTo("maria-nunez-4/cv.pdf");
        assertThat(guardado.getValue().getTamano()).isEqualTo(9);
        assertThat(baseDatos.descripcion()).contains("base de datos");
    }

    @Test
    void leeYEliminaPorRuta() {
        when(repositorio.findById("maria-nunez-4/cv.pdf"))
                .thenReturn(Optional.of(new ContenidoArchivo("maria-nunez-4/cv.pdf", "pdf".getBytes())));
        when(repositorio.findById("no-existe.pdf")).thenReturn(Optional.empty());

        assertThat(baseDatos.leer("maria-nunez-4/cv.pdf")).isEqualTo("pdf".getBytes());
        assertThatThrownBy(() -> baseDatos.leer("no-existe.pdf")).isInstanceOf(RecursoNoEncontradoException.class);

        baseDatos.eliminar("maria-nunez-4/cv.pdf");
        verify(repositorio).deleteById("maria-nunez-4/cv.pdf");
    }
}
