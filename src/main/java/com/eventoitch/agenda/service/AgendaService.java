package com.eventoitch.agenda.service;

import com.eventoitch.agenda.dto.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public interface AgendaService {

    AgendaResponseDTO reservar(AgendaRequestDTO request);

    AgendaResponseDTO getById(Long idAgenda);

    /** Todas las programaciones activas de un evento, ordenadas por fecha y hora. */
    List<AgendaResponseDTO> getByEvento(Long eventoId);

    List<AgendaResponseDTO> getAll();

    /** Busqueda por evento, espacio, fecha o rango de fechas, hora o rango de horas. */
    List<AgendaResponseDTO> buscar(AgendaFiltroDTO filtro);

    DisponibilidadDTO consultarDisponibilidad(Long espacioId, LocalDate fechaInicio, LocalDate fechaFin,
                                              LocalTime horaInicio, LocalTime horaFin);

    /**
     * Horarios ocupados de un espacio entre dos fechas, por dia (maximo 92 dias).
     * Si desde es null se usa hoy; si hasta es null, 30 dias despues de desde.
     * excluirAgendaId permite ignorar una reserva (p. ej. la que se esta reprogramando).
     */
    OcupacionEspacioDTO ocupacionEspacio(Long espacioId, LocalDate desde, LocalDate hasta, Long excluirAgendaId);

    AgendaResponseDTO actualizar(Long idAgenda, AgendaUpdateDTO request);

    /** Mantiene al dia el titulo copiado en las agendas del evento. */
    void actualizarTituloEvento(Long eventoId, String titulo);

    /** Libera una sola programacion. */
    void liberar(Long idAgenda);

    /** Libera todas las programaciones del evento. */
    void liberarPorEvento(Long eventoId);
}
