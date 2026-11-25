package com.eventoitch.agenda.dto;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Horarios ocupados de un espacio en un rango de fechas, desglosados por dia.
 * Una reserva de varios dias aparece en cada dia que abarca (con el mismo horario).
 * Solo se listan los dias que tienen alguna reserva: los demas dias estan libres todo el dia.
 */
public record OcupacionEspacioDTO(Long espacioId, String nombreEspacio, LocalDate desde, LocalDate hasta,
                                  List<Dia> dias) {

    public record Dia(LocalDate fecha, List<Franja> franjas) {
    }

    public record Franja(Long idAgenda, Long eventoId, String tituloEvento, LocalTime horaInicio, LocalTime horaFin) {
    }
}
