package cl.aquachile.aquafiles.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl.aquachile.aquafiles.dto.PanelJefaturaResponse;
import cl.aquachile.aquafiles.dto.PanelJefaturaResponse.CargaResponsable;
import cl.aquachile.aquafiles.dto.PanelJefaturaResponse.CasoAtrasado;
import cl.aquachile.aquafiles.entity.Candidato;
import cl.aquachile.aquafiles.entity.EstadoCandidato;
import cl.aquachile.aquafiles.exception.DatoInvalidoException;
import cl.aquachile.aquafiles.repository.CandidatoRepository;

// Indicadores para la jefatura: carga por responsable, etapas y casos atrasados.
// Solo lee datos; no modifica nada.
@Service
@Transactional(readOnly = true)
public class PanelJefaturaService {

    public static final String SIN_ASIGNAR = "Sin asignar";
    public static final String PENDIENTE = "Pendiente";
    public static final String EN_PROCESO = "En proceso";
    public static final String FINALIZADA = "Finalizada";

    private final CandidatoRepository candidatoRepository;
    private final int plazoDias;
    private final Clock reloj;

    @Autowired
    public PanelJefaturaService(CandidatoRepository candidatoRepository,
                                @Value("${app.jefatura.plazo-dias:7}") int plazoDias) {
        this(candidatoRepository, plazoDias, Clock.systemDefaultZone());
    }

    // Constructor para las pruebas: permite fijar el día de "hoy".
    PanelJefaturaService(CandidatoRepository candidatoRepository, int plazoDias, Clock reloj) {
        this.candidatoRepository = candidatoRepository;
        this.plazoDias = plazoDias;
        this.reloj = reloj;
    }

    public PanelJefaturaResponse panel(String responsable, String etapa, LocalDate desde, LocalDate hasta) {
        if (desde != null && hasta != null && desde.isAfter(hasta)) {
            throw new DatoInvalidoException("La fecha \"desde\" no puede ser posterior a la fecha \"hasta\".");
        }
        if (etapa != null && !etapa.isBlank() && !List.of(PENDIENTE, EN_PROCESO, FINALIZADA).contains(etapa)) {
            throw new DatoInvalidoException("La etapa debe ser Pendiente, En proceso o Finalizada.");
        }

        List<Candidato> todos = candidatoRepository.findAll();

        // La lista de responsables se arma con todos los casos, para que el filtro siempre muestre todas las opciones.
        List<String> responsables = todos.stream()
                .map(PanelJefaturaService::responsableDe)
                .distinct()
                .sorted()
                .toList();

        List<Candidato> filtrados = todos.stream()
                .filter(candidato -> vacio(responsable) || responsableDe(candidato).equals(responsable))
                .filter(candidato -> vacio(etapa) || etapaDe(candidato.getEstado()).equals(etapa))
                .filter(candidato -> desde == null || !candidato.getFechaSolicitud().isBefore(desde))
                .filter(candidato -> hasta == null || !candidato.getFechaSolicitud().isAfter(hasta))
                .toList();

        long pendientes = contarEtapa(filtrados, PENDIENTE);
        long enProceso = contarEtapa(filtrados, EN_PROCESO);
        long finalizadas = contarEtapa(filtrados, FINALIZADA);
        long agendadas = filtrados.stream().filter(candidato -> candidato.getEstado() == EstadoCandidato.AGENDADO).count();

        List<CasoAtrasado> atrasados = filtrados.stream()
                .filter(this::estaAtrasado)
                .map(candidato -> new CasoAtrasado(candidato.getId(), candidato.getNombre(), candidato.getCargo(),
                        responsableDe(candidato), etapaDe(candidato.getEstado()), diasEnEtapa(candidato)))
                .sorted(Comparator.comparingLong(CasoAtrasado::diasEnEtapa).reversed())
                .toList();

        Map<String, List<Candidato>> porResponsable = filtrados.stream()
                .collect(Collectors.groupingBy(PanelJefaturaService::responsableDe, TreeMap::new, Collectors.toList()));
        List<CargaResponsable> carga = porResponsable.entrySet().stream()
                .map(grupo -> new CargaResponsable(
                        grupo.getKey(),
                        grupo.getValue().size(),
                        contarEtapa(grupo.getValue(), EN_PROCESO),
                        contarEtapa(grupo.getValue(), FINALIZADA),
                        grupo.getValue().stream().filter(this::estaAtrasado).count()))
                .toList();

        return new PanelJefaturaResponse(filtrados.size(), pendientes, enProceso, agendadas, finalizadas,
                plazoDias, carga, atrasados, responsables);
    }

    // Misma regla que el frontend (obtenerEtapa): Pendiente, En proceso o Finalizada.
    static String etapaDe(EstadoCandidato estado) {
        return switch (estado) {
            case REVISION -> PENDIENTE;
            case FINALIZADO, RECHAZADO -> FINALIZADA;
            default -> EN_PROCESO;
        };
    }

    private static String responsableDe(Candidato candidato) {
        String responsable = candidato.getResponsable();
        return responsable == null || responsable.isBlank() ? SIN_ASIGNAR : responsable;
    }

    // Días en la etapa actual: desde la derivación si ya fue derivado; si no, desde la solicitud.
    private long diasEnEtapa(Candidato candidato) {
        LocalDate inicio = candidato.getFechaDerivacion() != null && !PENDIENTE.equals(etapaDe(candidato.getEstado()))
                ? candidato.getFechaDerivacion()
                : candidato.getFechaSolicitud();
        return ChronoUnit.DAYS.between(inicio, LocalDate.now(reloj));
    }

    // Un caso finalizado nunca está atrasado.
    private boolean estaAtrasado(Candidato candidato) {
        return !FINALIZADA.equals(etapaDe(candidato.getEstado())) && diasEnEtapa(candidato) > plazoDias;
    }

    private static long contarEtapa(List<Candidato> candidatos, String etapa) {
        return candidatos.stream().filter(candidato -> etapaDe(candidato.getEstado()).equals(etapa)).count();
    }

    private static boolean vacio(String texto) {
        return texto == null || texto.isBlank();
    }
}
