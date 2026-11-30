package com.eventoitch.agenda.repository;

import com.eventoitch.agenda.entity.Agenda;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public interface IAgendaRepository extends JpaRepository<Agenda, Long>, JpaSpecificationExecutor<Agenda> {

    List<Agenda> findByEventoIdAndEstatusOrderByFechaInicioAscHoraInicioAsc(Long eventoId, Integer estatus);

    /** Una reserva dada de baja identica a la pedida, para reactivarla en vez de duplicarla. */
    Optional<Agenda> findFirstByEventoIdAndEspacioIdAndFechaInicioAndFechaFinAndHoraInicioAndHoraFinAndEstatus(
            Long eventoId, Long espacioId, LocalDate fechaInicio, LocalDate fechaFin,
            LocalTime horaInicio, LocalTime horaFin, Integer estatus);

    /** Reservas activas y ocupadas de un espacio que tocan el rango de fechas (para mostrar sus horarios ocupados). */
    @Query("SELECT a FROM Agenda a WHERE a.espacioId = :espacioId " +
            "AND a.estatus = 1 AND a.estadoDisponibilidad = com.eventoitch.agenda.entity.EstadoDisponibilidad.OCUPADO " +
            "AND a.fechaInicio <= :hasta AND a.fechaFin >= :desde " +
            "AND (:excluirAgendaId IS NULL OR a.idAgenda <> :excluirAgendaId) " +
            "ORDER BY a.fechaInicio, a.horaInicio")
    List<Agenda> findOcupadas(@Param("espacioId") Long espacioId,
                              @Param("desde") LocalDate desde,
                              @Param("hasta") LocalDate hasta,
                              @Param("excluirAgendaId") Long excluirAgendaId);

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
