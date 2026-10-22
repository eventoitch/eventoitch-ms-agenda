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

    @NotNull(message = "espacioId es obligatorio")
    private Long espacioId;

    @NotNull(message = "fecha es obligatoria")
    private LocalDate fecha;

    @NotNull(message = "horaInicio es obligatoria")
    private LocalTime horaInicio;

    @NotNull(message = "horaFin es obligatoria")
    private LocalTime horaFin;
}
