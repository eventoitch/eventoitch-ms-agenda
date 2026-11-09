package com.eventoitch.agenda.dto;

import com.eventoitch.agenda.entity.EstadoDisponibilidad;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalTime;

@Builder
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class AgendaResponseDTO {

    private Long idAgenda;
    private Long eventoId;
    private String tituloEvento;
    private Long espacioId;
    private String nombreEspacio;
    private LocalDate fechaInicio;
    private LocalDate fechaFin;
    private LocalTime horaInicio;
    private LocalTime horaFin;
    private EstadoDisponibilidad estadoDisponibilidad;
    private Integer estatus;
}
