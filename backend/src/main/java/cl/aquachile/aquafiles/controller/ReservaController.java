package cl.aquachile.aquafiles.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import cl.aquachile.aquafiles.dto.ReprogramacionRequest;
import cl.aquachile.aquafiles.dto.ReservaRequest;
import cl.aquachile.aquafiles.dto.ReservaResponse;
import cl.aquachile.aquafiles.service.ReservaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/reservas")
@Tag(name = "Reservas (Google Calendar y Meet)", description = "Guardar, consultar y reprogramar entrevistas agendadas")
public class ReservaController {

    private final ReservaService reservaService;

    public ReservaController(ReservaService reservaService) {
        this.reservaService = reservaService;
    }

    // GET /api/v1/reservas?candidatoId=5 (ANALISTA y EVALUADOR). Devuelve una lista vacía si no hay reserva.
    @GetMapping
    @Operation(summary = "Consultar la reserva de entrevista de un candidato")
    public List<ReservaResponse> buscar(@RequestParam Long candidatoId) {
        return reservaService.buscarPorCandidato(candidatoId);
    }

    // POST /api/v1/reservas (EVALUADOR)
    @PostMapping
    @Operation(summary = "Guardar la entrevista creada en Google Calendar (id del evento, fecha, invitados y Meet)")
    public ResponseEntity<ReservaResponse> crear(@Valid @RequestBody ReservaRequest datos, Authentication autenticacion) {
        return ResponseEntity.status(HttpStatus.CREATED).body(reservaService.crear(datos, autenticacion.getName()));
    }

    // PUT /api/v1/reservas/{id} (EVALUADOR)
    @PutMapping("/{id}")
    @Operation(summary = "Reprogramar la entrevista: nueva fecha y hora, y opcionalmente nuevos invitados")
    public ReservaResponse reprogramar(@PathVariable Long id, @Valid @RequestBody ReprogramacionRequest datos) {
        return reservaService.reprogramar(id, datos);
    }
}
