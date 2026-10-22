package com.eventoitch.agenda.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalTime;

@Entity
@Table(name = "agenda", uniqueConstraints = @UniqueConstraint(columnNames = "eventoId"))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Agenda {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idAgenda;

    @Column(name = "eventoId", nullable = false)
    private Long eventoId;

    @Column(name = "espacioId", nullable = false)
    private Long espacioId;

    @Column(name = "fecha", nullable = false)
    private LocalDate fecha;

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
