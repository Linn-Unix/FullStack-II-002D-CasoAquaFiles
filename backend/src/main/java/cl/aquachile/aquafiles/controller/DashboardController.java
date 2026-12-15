package cl.aquachile.aquafiles.controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import cl.aquachile.aquafiles.dto.DashboardResponse;
import cl.aquachile.aquafiles.dto.PanelJefaturaResponse;
import cl.aquachile.aquafiles.service.DashboardService;
import cl.aquachile.aquafiles.service.PanelJefaturaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@Tag(name = "Dashboard", description = "Indicadores del proceso para el analista y la jefatura (solo lectura)")
public class DashboardController {

    private final DashboardService dashboardService;
    private final PanelJefaturaService panelJefaturaService;

    public DashboardController(DashboardService dashboardService, PanelJefaturaService panelJefaturaService) {
        this.dashboardService = dashboardService;
        this.panelJefaturaService = panelJefaturaService;
    }

    // GET /api/v1/dashboard/resumen (ANALISTA y JEFATURA)
    @GetMapping("/api/v1/dashboard/resumen")
    @Operation(summary = "Resumen general por estado, familia, ubicación y tiempos promedio")
    public DashboardResponse resumen() {
        return dashboardService.resumen();
    }

    // GET /api/v1/dashboard/jefatura?responsable=&etapa=&desde=&hasta= (ANALISTA y JEFATURA)
    @GetMapping("/api/v1/dashboard/jefatura")
    @Operation(summary = "Panel de jefatura: carga por responsable, etapas y casos atrasados (con filtros opcionales)")
    public PanelJefaturaResponse panelJefatura(
            @RequestParam(required = false) String responsable,
            @RequestParam(required = false) String etapa,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return panelJefaturaService.panel(responsable, etapa, desde, hasta);
    }
}
