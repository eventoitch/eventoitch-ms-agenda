package com.eventoitch.agenda.repository;

import com.eventoitch.agenda.entity.Agenda;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public interface IAgendaRepository extends JpaRepository<Agenda, Long>, JpaSpecificationExecutor<Agenda> {

    List<Agenda> findByEventoIdAndEstatusOrderByFechaInicioAscHoraInicioAsc(Long eventoId, Integer estatus);

    List<Agenda> findByEstatus(Integer estatus);

    /**
     * Reservas activas del espacio que se traslapan con el rango de fechas y de horas pedido
     * (excluyendo una agenda, si aplica, para poder reprogramarla sin chocar consigo misma).
     */
    @Query("SELECT a FROM Agenda a WHERE a.espacioId = :espacioId " +
            "AND a.estatus = 1 AND a.estadoDisponibilidad = com.eventoitch.agenda.entity.EstadoDisponibilidad.OCUPADO " +
            "AND a.fechaInicio <= :fechaFin AND a.fechaFin >= :fechaInicio " +
            "AND a.horaInicio < :horaFin AND a.horaFin > :horaInicio " +
            "AND (:excluirAgendaId IS NULL OR a.idAgenda <> :excluirAgendaId)")
    List<Agenda> findConflictos(@Param("espacioId") Long espacioId,
                                @Param("fechaInicio") LocalDate fechaInicio,
                                @Param("fechaFin") LocalDate fechaFin,
                                @Param("horaInicio") LocalTime horaInicio,
                                @Param("horaFin") LocalTime horaFin,
                                @Param("excluirAgendaId") Long excluirAgendaId);
}
