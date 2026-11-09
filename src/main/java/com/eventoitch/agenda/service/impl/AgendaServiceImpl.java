package com.eventoitch.agenda.service.impl;

import com.eventoitch.agenda.client.EspacioClient;
import com.eventoitch.agenda.dto.*;
import com.eventoitch.agenda.entity.Agenda;
import com.eventoitch.agenda.entity.EstadoDisponibilidad;
import com.eventoitch.agenda.mapper.AgendaMapper;
import com.eventoitch.agenda.repository.AgendaSpecs;
import com.eventoitch.agenda.repository.IAgendaRepository;
import com.eventoitch.agenda.service.AgendaService;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Primary;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Primary
@Slf4j
@Service
@RequiredArgsConstructor
public class AgendaServiceImpl implements AgendaService {

    private final IAgendaRepository iAgendaRepository;
    private final EspacioClient espacioClient;

    @Override
    @Transactional
    public AgendaResponseDTO reservar(AgendaRequestDTO request) {
        log.info("Reservando espacio {} para evento {}", request.getEspacioId(), request.getEventoId());
        LocalDate fechaFin = request.getFechaFin() != null ? request.getFechaFin() : request.getFechaInicio();
        validarRangos(request.getFechaInicio(), fechaFin, request.getHoraInicio(), request.getHoraFin());
        EspacioDTO espacio = validarEspacio(request.getEspacioId());
        validarSinConflictos(request.getEspacioId(), request.getFechaInicio(), fechaFin,
                request.getHoraInicio(), request.getHoraFin(), null);

        Agenda agenda = AgendaMapper.mapToAgenda(request);
        agenda.setNombreEspacio(espacio.getNombre());
        return AgendaMapper.mapToAgendaResponseDTO(iAgendaRepository.save(agenda));
    }

    @Override
    public AgendaResponseDTO getById(Long idAgenda) {
        return AgendaMapper.mapToAgendaResponseDTO(getAgendaActivaOrThrow(idAgenda));
    }

    @Override
    public List<AgendaResponseDTO> getByEvento(Long eventoId) {
        return iAgendaRepository.findByEventoIdAndEstatusOrderByFechaInicioAscHoraInicioAsc(eventoId, 1)
                .stream().map(AgendaMapper::mapToAgendaResponseDTO).toList();
    }

    @Override
    public List<AgendaResponseDTO> getAll() {
        return iAgendaRepository.findByEstatus(1).stream().map(AgendaMapper::mapToAgendaResponseDTO).toList();
    }

    @Override
    public List<AgendaResponseDTO> buscar(AgendaFiltroDTO filtro) {
        validarFiltro(filtro);
        Sort orden = Sort.by("fechaInicio", "horaInicio");
        return iAgendaRepository.findAll(AgendaSpecs.desde(filtro), orden)
                .stream().map(AgendaMapper::mapToAgendaResponseDTO).toList();
    }

    @Override
    public DisponibilidadDTO consultarDisponibilidad(Long espacioId, LocalDate fechaInicio, LocalDate fechaFin,
                                                     LocalTime horaInicio, LocalTime horaFin) {
        LocalDate fin = fechaFin != null ? fechaFin : fechaInicio;
        validarRangos(fechaInicio, fin, horaInicio, horaFin);
        List<AgendaResponseDTO> conflictos = iAgendaRepository
                .findConflictos(espacioId, fechaInicio, fin, horaInicio, horaFin, null)
                .stream().map(AgendaMapper::mapToAgendaResponseDTO).toList();
        return DisponibilidadDTO.builder().disponible(conflictos.isEmpty()).conflictos(conflictos).build();
    }

    @Override
    @Transactional
    public AgendaResponseDTO actualizar(Long idAgenda, AgendaUpdateDTO request) {
        Agenda agenda = getAgendaActivaOrThrow(idAgenda);
        Long espacioId = request.getEspacioId() != null ? request.getEspacioId() : agenda.getEspacioId();
        LocalDate fechaInicio = request.getFechaInicio() != null ? request.getFechaInicio() : agenda.getFechaInicio();
        LocalDate fechaFin = request.getFechaFin();
        if (fechaFin == null) {
            // Si solo se mueve el inicio, se conserva la duracion en dias.
            long dias = ChronoUnit.DAYS.between(agenda.getFechaInicio(), agenda.getFechaFin());
            fechaFin = fechaInicio.plusDays(dias);
        }
        LocalTime horaInicio = request.getHoraInicio() != null ? request.getHoraInicio() : agenda.getHoraInicio();
        LocalTime horaFin = request.getHoraFin() != null ? request.getHoraFin() : agenda.getHoraFin();

        validarRangos(fechaInicio, fechaFin, horaInicio, horaFin);
        if (!espacioId.equals(agenda.getEspacioId())) {
            agenda.setNombreEspacio(validarEspacio(espacioId).getNombre());
        }
        validarSinConflictos(espacioId, fechaInicio, fechaFin, horaInicio, horaFin, idAgenda);

        agenda.setEspacioId(espacioId);
        agenda.setFechaInicio(fechaInicio);
        agenda.setFechaFin(fechaFin);
        agenda.setHoraInicio(horaInicio);
        agenda.setHoraFin(horaFin);
        agenda.setEstadoDisponibilidad(EstadoDisponibilidad.OCUPADO);
        log.info("Agenda {} actualizada", idAgenda);
        return AgendaMapper.mapToAgendaResponseDTO(iAgendaRepository.save(agenda));
    }

    @Override
    @Transactional
    public void actualizarTituloEvento(Long eventoId, String titulo) {
        List<Agenda> agendas = iAgendaRepository.findByEventoIdAndEstatusOrderByFechaInicioAscHoraInicioAsc(eventoId, 1);
        agendas.forEach(a -> a.setTituloEvento(titulo));
        iAgendaRepository.saveAll(agendas);
    }

    @Override
    @Transactional
    public void liberar(Long idAgenda) {
        liberarAgenda(getAgendaActivaOrThrow(idAgenda));
    }

    @Override
    @Transactional
    public void liberarPorEvento(Long eventoId) {
        List<Agenda> agendas = iAgendaRepository.findByEventoIdAndEstatusOrderByFechaInicioAscHoraInicioAsc(eventoId, 1);
        if (agendas.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "El evento " + eventoId + " no tiene agenda");
        }
        agendas.forEach(this::liberarAgenda);
    }

    private void liberarAgenda(Agenda agenda) {
        agenda.setEstadoDisponibilidad(EstadoDisponibilidad.DISPONIBLE);
        agenda.setEstatus(0);
        iAgendaRepository.save(agenda);
        log.info("Espacio {} liberado (agenda {}, evento {})", agenda.getEspacioId(), agenda.getIdAgenda(),
                agenda.getEventoId());
    }

    private Agenda getAgendaActivaOrThrow(Long idAgenda) {
        return iAgendaRepository.findById(idAgenda)
                .filter(a -> a.getEstatus() == 1)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Agenda no encontrada: " + idAgenda));
    }

    private void validarFiltro(AgendaFiltroDTO f) {
        if (f.getFechaDesde() != null && f.getFechaHasta() != null && f.getFechaHasta().isBefore(f.getFechaDesde())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "fechaHasta debe ser igual o posterior a fechaDesde");
        }
        if (f.getHoraDesde() != null && f.getHoraHasta() != null && !f.getHoraHasta().isAfter(f.getHoraDesde())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "horaHasta debe ser posterior a horaDesde");
        }
    }

    private void validarRangos(LocalDate fechaInicio, LocalDate fechaFin, LocalTime horaInicio, LocalTime horaFin) {
        if (fechaFin.isBefore(fechaInicio)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "fechaFin debe ser igual o posterior a fechaInicio");
        }
        if (!horaFin.isAfter(horaInicio)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "horaFin debe ser posterior a horaInicio");
        }
    }

    private void validarSinConflictos(Long espacioId, LocalDate fechaInicio, LocalDate fechaFin,
                                      LocalTime horaInicio, LocalTime horaFin, Long excluirAgendaId) {
        List<Agenda> conflictos = iAgendaRepository.findConflictos(espacioId, fechaInicio, fechaFin,
                horaInicio, horaFin, excluirAgendaId);
        if (!conflictos.isEmpty()) {
            Agenda c = conflictos.get(0);
            log.warn("Traslape en espacio {} del {} al {} con el evento {}", espacioId, fechaInicio, fechaFin,
                    c.getEventoId());
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "El espacio " + espacioId + " ya esta ocupado del " + c.getFechaInicio() + " al " + c.getFechaFin()
                            + " de " + c.getHoraInicio() + " a " + c.getHoraFin() + " (evento " + c.getEventoId() + ")");
        }
    }

    /** Fallar fuerte al escribir: el espacio debe existir, estar activo y disponible. */
    private EspacioDTO validarEspacio(Long espacioId) {
        EspacioDTO espacio;
        try {
            espacio = espacioClient.getEspacioById(espacioId);
        } catch (FeignException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Espacio no encontrado: " + espacioId);
        } catch (FeignException e) {
            log.error("Error consultando Espacios: {}", e.getMessage());
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "El servicio de Espacios no responde");
        }
        if (espacio.getEstatus() != null && espacio.getEstatus() == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Espacio inactivo: " + espacioId);
        }
        if (espacio.getEstado() != null && !"DISPONIBLE".equalsIgnoreCase(espacio.getEstado())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "El espacio " + espacioId + " no esta disponible (" + espacio.getEstado() + ")");
        }
        return espacio;
    }
}
