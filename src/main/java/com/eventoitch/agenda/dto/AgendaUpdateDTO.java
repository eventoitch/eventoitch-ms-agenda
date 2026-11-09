package com.eventoitch.agenda.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalTime;

/** Reprogramacion o cambio de espacio: los campos que vengan nulos se conservan. */
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class AgendaUpdateDTO {

    private Long espacioId;
    private LocalDate fechaInicio;
    private LocalDate fechaFin;
    private LocalTime horaInicio;
    private LocalTime horaFin;
}
