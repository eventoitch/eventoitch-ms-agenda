package com.eventoitch.agenda.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalTime;

@Entity
@Table(name = "agenda")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Agenda {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idAgenda;

    /** Un evento puede tener muchas agendas (distintas fechas, espacios o ciclos escolares). */
    @Column(name = "eventoId", nullable = false)
    private Long eventoId;

    /** Copia del titulo del evento para poder buscar por nombre sin consultar Eventos. */
    @Column(name = "tituloEvento")
    private String tituloEvento;

    @Column(name = "espacioId", nullable = false)
    private Long espacioId;

    /** Copia del nombre del espacio para poder buscar por lugar sin consultar Espacios. */
    @Column(name = "nombreEspacio")
    private String nombreEspacio;

    /** Primer dia de esta programacion. */
    @Column(name = "fechaInicio", nullable = false)
    private LocalDate fechaInicio;

    /** Ultimo dia de esta programacion (igual a fechaInicio si es de un solo dia). */
    @Column(name = "fechaFin", nullable = false)
    private LocalDate fechaFin;

    /** Horario diario, de horaInicio a horaFin, en cada dia entre fechaInicio y fechaFin. */

    @Column(name = "horaInicio", nullable = false)
    private LocalTime horaInicio;

    @Column(name = "horaFin", nullable = false)
    private LocalTime horaFin;

    @Enumerated(EnumType.STRING)
    @Column(name = "estadoDisponibilidad", nullable = false)
    private EstadoDisponibilidad estadoDisponibilidad;

    /** 1 = activo, 0 = inactivo (borrado logico). */
    @Column(name = "estatus", nullable = false)
    private Integer estatus;
}
