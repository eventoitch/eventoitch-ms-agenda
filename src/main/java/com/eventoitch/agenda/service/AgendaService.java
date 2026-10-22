package com.eventoitch.agenda.service;

import com.eventoitch.agenda.dto.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public interface AgendaService {

    AgendaResponseDTO reservar(AgendaRequestDTO request);

    AgendaResponseDTO getById(Long idAgenda);

    AgendaResponseDTO getByEvento(Long eventoId);

    List<AgendaResponseDTO> getAll();

    List<AgendaResponseDTO> getByEspacioYFecha(Long espacioId, LocalDate fecha);

    DisponibilidadDTO consultarDisponibilidad(Long espacioId, LocalDate fecha, LocalTime horaInicio, LocalTime horaFin);

    AgendaResponseDTO actualizarPorEvento(Long eventoId, AgendaUpdateDTO request);

    void liberarPorEvento(Long eventoId);
}
