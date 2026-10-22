package com.eventoitch.agenda.repository;

import com.eventoitch.agenda.entity.Agenda;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public interface IAgendaRepository extends JpaRepository<Agenda, Long> {

    Optional<Agenda> findByEventoId(Long eventoId);

    List<Agenda> findByEstatus(Integer estatus);

    List<Agenda> findByEspacioIdAndFechaAndEstatusOrderByHoraInicio(Long espacioId, LocalDate fecha, Integer estatus);

    /** Reservas activas del espacio que se traslapan con el rango pedido (excluyendo un evento, si aplica). */
    @Query("SELECT a FROM Agenda a WHERE a.espacioId = :espacioId AND a.fecha = :fecha " +
            "AND a.estatus = 1 AND a.estadoDisponibilidad = com.eventoitch.agenda.entity.EstadoDisponibilidad.OCUPADO " +
            "AND a.horaInicio < :horaFin AND a.horaFin > :horaInicio " +
            "AND (:excluirEventoId IS NULL OR a.eventoId <> :excluirEventoId)")
    List<Agenda> findConflictos(@Param("espacioId") Long espacioId,
                                @Param("fecha") LocalDate fecha,
                                @Param("horaInicio") LocalTime horaInicio,
                                @Param("horaFin") LocalTime horaFin,
                                @Param("excluirEventoId") Long excluirEventoId);
}
