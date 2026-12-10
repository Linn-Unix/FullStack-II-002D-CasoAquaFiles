package cl.aquachile.aquafiles.dto;

import java.util.List;

// Indicadores del panel de jefatura (solo lectura).
public record PanelJefaturaResponse(
        long postulaciones,
        long pendientes,
        long enProceso,
        long entrevistasAgendadas,
        long finalizadas,
        int plazoDias,
        List<CargaResponsable> porResponsable,
        List<CasoAtrasado> atrasados,
        List<String> responsables) {

    // Carga de trabajo de cada evaluador o responsable.
    public record CargaResponsable(
            String responsable,
            long asignados,
            long enProceso,
            long finalizados,
            long atrasados) {
    }

    // Caso que lleva más días que el plazo en la misma etapa.
    public record CasoAtrasado(
            Long id,
            String nombre,
            String cargo,
            String responsable,
            String etapa,
            long diasEnEtapa) {
    }
}
