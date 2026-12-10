package cl.aquachile.aquafiles.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import cl.aquachile.aquafiles.dto.PanelJefaturaResponse;
import cl.aquachile.aquafiles.dto.PanelJefaturaResponse.CargaResponsable;
import cl.aquachile.aquafiles.entity.Candidato;
import cl.aquachile.aquafiles.entity.EstadoCandidato;
import cl.aquachile.aquafiles.exception.DatoInvalidoException;
import cl.aquachile.aquafiles.repository.CandidatoRepository;

class PanelJefaturaServiceTest {

    // "Hoy" fijo: 10 de diciembre de 2026.
    private static final LocalDate HOY = LocalDate.of(2026, 12, 10);

    private PanelJefaturaService servicio;

    @BeforeEach
    void preparar() {
        CandidatoRepository repositorio = mock(CandidatoRepository.class);
        Clock reloj = Clock.fixed(HOY.atStartOfDay(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        servicio = new PanelJefaturaService(repositorio, 7, reloj);

        when(repositorio.findAll()).thenReturn(List.of(
                // Pendiente hace 2 días: a tiempo.
                candidato("Valentina Soto", EstadoCandidato.REVISION, null, HOY.minusDays(2), null),
                // Pendiente hace 12 días: atrasado (sin responsable).
                candidato("Matías Rivas", EstadoCandidato.REVISION, null, HOY.minusDays(12), null),
                // Derivado hace 9 días a Luis Herrera: atrasado.
                candidato("Javiera Muñoz", EstadoCandidato.DERIVADO, "Luis Herrera", HOY.minusDays(20), HOY.minusDays(9)),
                // Agendado hace 3 días a Luis Herrera: a tiempo.
                candidato("Tomás Pérez", EstadoCandidato.AGENDADO, "Luis Herrera", HOY.minusDays(15), HOY.minusDays(3)),
                // Finalizado: nunca atrasado, aunque sea antiguo.
                candidato("Camila Rojas", EstadoCandidato.FINALIZADO, "Andrea Vidal", HOY.minusDays(40), HOY.minusDays(30))));
    }

    @Test
    void calculaEtapasEntrevistasYCasosAtrasados() {
        PanelJefaturaResponse panel = servicio.panel(null, null, null, null);

        assertThat(panel.postulaciones()).isEqualTo(5);
        assertThat(panel.pendientes()).isEqualTo(2);
        assertThat(panel.enProceso()).isEqualTo(2);
        assertThat(panel.entrevistasAgendadas()).isEqualTo(1);
        assertThat(panel.finalizadas()).isEqualTo(1);
        assertThat(panel.plazoDias()).isEqualTo(7);

        // Los atrasados vienen ordenados del más antiguo al más reciente.
        assertThat(panel.atrasados()).extracting("nombre").containsExactly("Matías Rivas", "Javiera Muñoz");
        assertThat(panel.atrasados().get(0).diasEnEtapa()).isEqualTo(12);
        assertThat(panel.atrasados().get(1).etapa()).isEqualTo("En proceso");
        assertThat(panel.responsables()).containsExactly("Andrea Vidal", "Luis Herrera", "Sin asignar");
    }

    @Test
    void agrupaLaCargaDeTrabajoPorResponsable() {
        List<CargaResponsable> carga = servicio.panel(null, null, null, null).porResponsable();

        CargaResponsable luis = carga.stream().filter(fila -> fila.responsable().equals("Luis Herrera")).findFirst().orElseThrow();
        assertThat(luis.asignados()).isEqualTo(2);
        assertThat(luis.enProceso()).isEqualTo(2);
        assertThat(luis.atrasados()).isEqualTo(1);

        CargaResponsable andrea = carga.stream().filter(fila -> fila.responsable().equals("Andrea Vidal")).findFirst().orElseThrow();
        assertThat(andrea.finalizados()).isEqualTo(1);
        assertThat(andrea.atrasados()).isZero();
    }

    @Test
    void filtraPorResponsableEtapaYFechas() {
        assertThat(servicio.panel("Luis Herrera", null, null, null).postulaciones()).isEqualTo(2);
        assertThat(servicio.panel(null, "Pendiente", null, null).postulaciones()).isEqualTo(2);
        assertThat(servicio.panel(null, null, HOY.minusDays(16), HOY).postulaciones()).isEqualTo(3);
        // Aunque se filtre, la lista de responsables para el filtro sigue completa.
        assertThat(servicio.panel("Luis Herrera", null, null, null).responsables()).hasSize(3);
    }

    @Test
    void rechazaFiltrosInvalidos() {
        assertThatThrownBy(() -> servicio.panel(null, null, HOY, HOY.minusDays(1)))
                .isInstanceOf(DatoInvalidoException.class);
        assertThatThrownBy(() -> servicio.panel(null, "Cualquiera", null, null))
                .isInstanceOf(DatoInvalidoException.class);
    }

    private Candidato candidato(String nombre, EstadoCandidato estado, String responsable,
                                LocalDate solicitud, LocalDate derivacion) {
        Candidato candidato = new Candidato();
        candidato.setNombre(nombre);
        candidato.setCargo("Técnico de Mantención");
        candidato.setEstado(estado);
        candidato.setResponsable(responsable);
        candidato.setFechaSolicitud(solicitud);
        candidato.setFechaDerivacion(derivacion);
        return candidato;
    }
}
