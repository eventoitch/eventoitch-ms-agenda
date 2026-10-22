package com.eventoitch.agenda.controller;

import com.eventoitch.agenda.dto.*;
import com.eventoitch.agenda.service.AgendaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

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
        return ResponseEntity.status(HttpStatus.CREATED).body(agendaService.reservar(request));
    }

    @GetMapping
    public ResponseEntity<List<AgendaResponseDTO>> getAll() {
        return ResponseEntity.ok(agendaService.getAll());
    }

    @GetMapping("{idAgenda}")
    public ResponseEntity<AgendaResponseDTO> getById(@PathVariable Long idAgenda) {
        return ResponseEntity.ok(agendaService.getById(idAgenda));
    }

    @GetMapping("evento/{eventoId}")
    public ResponseEntity<AgendaResponseDTO> getByEvento(@PathVariable Long eventoId) {
        return ResponseEntity.ok(agendaService.getByEvento(eventoId));
    }

    @GetMapping("espacio/{espacioId}")
    public ResponseEntity<List<AgendaResponseDTO>> getByEspacio(
            @PathVariable Long espacioId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return ResponseEntity.ok(agendaService.getByEspacioYFecha(espacioId, fecha));
    }

    @GetMapping("disponibilidad")
    public ResponseEntity<DisponibilidadDTO> disponibilidad(
            @RequestParam Long espacioId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime horaInicio,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime horaFin) {
        return ResponseEntity.ok(agendaService.consultarDisponibilidad(espacioId, fecha, horaInicio, horaFin));
    }

    @PutMapping("evento/{eventoId}")
    public ResponseEntity<AgendaResponseDTO> actualizar(@PathVariable Long eventoId,
                                                        @RequestBody AgendaUpdateDTO request) {
        return ResponseEntity.ok(agendaService.actualizarPorEvento(eventoId, request));
    }

    @DeleteMapping("evento/{eventoId}")
    public ResponseEntity<Void> liberar(@PathVariable Long eventoId) {
        agendaService.liberarPorEvento(eventoId);
        return ResponseEntity.noContent().build();
    }
}
