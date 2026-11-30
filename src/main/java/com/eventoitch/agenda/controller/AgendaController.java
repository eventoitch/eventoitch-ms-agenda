package com.eventoitch.agenda.controller;

import com.eventoitch.agenda.dto.*;
import com.eventoitch.agenda.service.AgendaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@RestController
@RequestMapping(value = "api/agenda")
@RequiredArgsConstructor
public class AgendaController {

    private final AgendaService agendaService;

    @PostMapping("reservar")
    public ResponseEntity<AgendaResponseDTO> reservar(@Valid @RequestBody AgendaRequestDTO request) {
        AgendaResponseDTO creada = agendaService.reservar(request);
        return ResponseEntity.created(URI.create("/api/agenda/" + creada.getIdAgenda())).body(creada);
    }

    @GetMapping("{idAgenda}")
    public ResponseEntity<AgendaResponseDTO> getById(@PathVariable Long idAgenda) {
        return ResponseEntity.ok(agendaService.getById(idAgenda));
    }

    @GetMapping("evento/{eventoId}")
    public ResponseEntity<List<AgendaResponseDTO>> getByEvento(@PathVariable Long eventoId) {
        return ResponseEntity.ok(agendaService.getByEvento(eventoId));
    }

    /** Listado unico de agendas activas. Parametros opcionales, combinados con AND; sin parametros las devuelve todas. */
    @GetMapping("buscar")
    public ResponseEntity<List<AgendaResponseDTO>> buscar(
            @RequestParam(required = false) Long eventoId,
            @RequestParam(required = false) String evento,
            @RequestParam(required = false) Long espacioId,
            @RequestParam(required = false) String espacio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaDesde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaHasta,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime hora,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime horaDesde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime horaHasta) {
        AgendaFiltroDTO filtro = AgendaFiltroDTO.builder().eventoId(eventoId).evento(evento)
                .espacioId(espacioId).espacio(espacio).fecha(fecha).fechaDesde(fechaDesde).fechaHasta(fechaHasta)
                .hora(hora).horaDesde(horaDesde).horaHasta(horaHasta).build();
        return ResponseEntity.ok(agendaService.buscar(filtro));
    }

    /** Horarios ocupados de un espacio por dia. Ej: GET api/agenda/espacio/1/ocupacion?desde=2026-12-01&hasta=2026-12-31 */
    @GetMapping("espacio/{espacioId}/ocupacion")
    public ResponseEntity<OcupacionEspacioDTO> ocupacion(
            @PathVariable Long espacioId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(required = false) Long excluirAgendaId) {
        return ResponseEntity.ok(agendaService.ocupacionEspacio(espacioId, desde, hasta, excluirAgendaId));
    }

    @GetMapping("disponibilidad")
    public ResponseEntity<DisponibilidadDTO> disponibilidad(
            @RequestParam Long espacioId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFin,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime horaInicio,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime horaFin) {
        return ResponseEntity.ok(agendaService.consultarDisponibilidad(espacioId, fechaInicio, fechaFin,
                horaInicio, horaFin));
    }

    @PutMapping("{idAgenda}")
    public ResponseEntity<AgendaResponseDTO> actualizar(@PathVariable Long idAgenda,
                                                        @RequestBody AgendaUpdateDTO request) {
        return ResponseEntity.ok(agendaService.actualizar(idAgenda, request));
    }

    @PutMapping("evento/{eventoId}/titulo")
    public ResponseEntity<Void> actualizarTitulo(@PathVariable Long eventoId, @RequestBody TituloEventoDTO request) {
        agendaService.actualizarTituloEvento(eventoId, request.getTitulo());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("{idAgenda}")
    public ResponseEntity<Void> liberar(@PathVariable Long idAgenda) {
        agendaService.liberar(idAgenda);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("evento/{eventoId}")
    public ResponseEntity<Void> liberarPorEvento(@PathVariable Long eventoId) {
        agendaService.liberarPorEvento(eventoId);
        return ResponseEntity.noContent().build();
    }
}
