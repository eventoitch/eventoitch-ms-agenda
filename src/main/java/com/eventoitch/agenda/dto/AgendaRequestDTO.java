package com.eventoitch.agenda.dto;

import jakarta.validation.constraints.NotNull;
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
public class AgendaRequestDTO {

    @NotNull(message = "eventoId es obligatorio")
    private Long eventoId;

    /** Titulo del evento; se guarda para buscar por nombre. */
    private String tituloEvento;

    @NotNull(message = "espacioId es obligatorio")
    private Long espacioId;

    @NotNull(message = "fechaInicio es obligatoria")
    private LocalDate fechaInicio;

    /** Si no viene, el evento dura un solo dia (fechaInicio). */
    private LocalDate fechaFin;

    @NotNull(message = "horaInicio es obligatoria")
    private LocalTime horaInicio;

    @NotNull(message = "horaFin es obligatoria")
    private LocalTime horaFin;
}
