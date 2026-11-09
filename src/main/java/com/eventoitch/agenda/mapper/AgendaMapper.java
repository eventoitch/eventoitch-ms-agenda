package com.eventoitch.agenda.mapper;

import com.eventoitch.agenda.dto.AgendaRequestDTO;
import com.eventoitch.agenda.dto.AgendaResponseDTO;
import com.eventoitch.agenda.entity.Agenda;
import com.eventoitch.agenda.entity.EstadoDisponibilidad;

public class AgendaMapper {

    private AgendaMapper() {
    }

    public static Agenda mapToAgenda(AgendaRequestDTO dto) {
        Agenda agenda = new Agenda();
        applyRequest(agenda, dto);
        return agenda;
    }

    /** Copia los datos del request sobre la entidad y la deja activa y ocupada. */
    public static void applyRequest(Agenda agenda, AgendaRequestDTO dto) {
        agenda.setEventoId(dto.getEventoId());
        agenda.setTituloEvento(dto.getTituloEvento());
        agenda.setEspacioId(dto.getEspacioId());
        agenda.setFechaInicio(dto.getFechaInicio());
        agenda.setFechaFin(dto.getFechaFin() != null ? dto.getFechaFin() : dto.getFechaInicio());
        agenda.setHoraInicio(dto.getHoraInicio());
        agenda.setHoraFin(dto.getHoraFin());
        agenda.setEstadoDisponibilidad(EstadoDisponibilidad.OCUPADO);
        agenda.setEstatus(1);
    }

    public static AgendaResponseDTO mapToAgendaResponseDTO(Agenda agenda) {
        return AgendaResponseDTO.builder()
                .idAgenda(agenda.getIdAgenda())
                .eventoId(agenda.getEventoId())
                .tituloEvento(agenda.getTituloEvento())
                .espacioId(agenda.getEspacioId())
                .nombreEspacio(agenda.getNombreEspacio())
                .fechaInicio(agenda.getFechaInicio())
                .fechaFin(agenda.getFechaFin())
                .horaInicio(agenda.getHoraInicio())
                .horaFin(agenda.getHoraFin())
                .estadoDisponibilidad(agenda.getEstadoDisponibilidad())
                .estatus(agenda.getEstatus())
                .build();
    }
}
