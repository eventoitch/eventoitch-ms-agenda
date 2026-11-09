package com.eventoitch.agenda.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalTime;

/** Filtros de busqueda de agenda. Todos son opcionales y se combinan con AND. */
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class AgendaFiltroDTO {

    private Long eventoId;
    /** Parte del titulo del evento (sin distinguir mayusculas). */
    private String evento;

    private Long espacioId;
    /** Parte del nombre del espacio (sin distinguir mayusculas). */
    private String espacio;

    /** Dia especifico: agendas cuyo rango de fechas lo incluye. */
    private LocalDate fecha;
    /** Rango de fechas: agendas que se traslapan con [fechaDesde, fechaHasta]. Cada extremo es opcional. */
    private LocalDate fechaDesde;
    private LocalDate fechaHasta;

    /** Hora especifica: agendas en curso a esa hora (horaInicio <= hora < horaFin). */
    private LocalTime hora;
    /** Rango de horas: agendas que se traslapan con [horaDesde, horaHasta]. Cada extremo es opcional. */
    private LocalTime horaDesde;
    private LocalTime horaHasta;
}
