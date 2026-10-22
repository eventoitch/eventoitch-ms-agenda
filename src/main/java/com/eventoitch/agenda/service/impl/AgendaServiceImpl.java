package com.eventoitch.agenda.service.impl;

import com.eventoitch.agenda.client.EspacioClient;
import com.eventoitch.agenda.dto.*;
import com.eventoitch.agenda.entity.Agenda;
import com.eventoitch.agenda.entity.EstadoDisponibilidad;
import com.eventoitch.agenda.mapper.AgendaMapper;
import com.eventoitch.agenda.repository.IAgendaRepository;
import com.eventoitch.agenda.service.AgendaService;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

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
        validarRango(request.getHoraInicio(), request.getHoraFin());
        validarEspacio(request.getEspacioId());
        validarSinConflictos(request.getEspacioId(), request.getFecha(), request.getHoraInicio(),
                request.getHoraFin(), request.getEventoId());

        Optional<Agenda> existente = iAgendaRepository.findByEventoId(request.getEventoId());
        Agenda agenda;
        if (existente.isPresent()) {
            if (existente.get().getEstatus() == 1) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "El evento " + request.getEventoId() + " ya tiene una reserva en la agenda");
            }
            log.info("Reactivando reserva inactiva del evento {}", request.getEventoId());
            agenda = existente.get();
            AgendaMapper.applyRequest(agenda, request);
        } else {
            agenda = AgendaMapper.mapToAgenda(request);
        }
        return AgendaMapper.mapToAgendaResponseDTO(iAgendaRepository.save(agenda));
    }

    @Override
    public AgendaResponseDTO getById(Long idAgenda) {
        Agenda agenda = iAgendaRepository.findById(idAgenda)
                .filter(a -> a.getEstatus() == 1)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Agenda no encontrada: " + idAgenda));
        return AgendaMapper.mapToAgendaResponseDTO(agenda);
    }

    @Override
    public AgendaResponseDTO getByEvento(Long eventoId) {
        return AgendaMapper.mapToAgendaResponseDTO(getAgendaActivaOrThrow(eventoId));
    }

    @Override
    public List<AgendaResponseDTO> getAll() {
        return iAgendaRepository.findByEstatus(1).stream().map(AgendaMapper::mapToAgendaResponseDTO).toList();
    }

    @Override
    public List<AgendaResponseDTO> getByEspacioYFecha(Long espacioId, LocalDate fecha) {
        return iAgendaRepository.findByEspacioIdAndFechaAndEstatusOrderByHoraInicio(espacioId, fecha, 1)
                .stream().map(AgendaMapper::mapToAgendaResponseDTO).toList();
    }

    @Override
    public DisponibilidadDTO consultarDisponibilidad(Long espacioId, LocalDate fecha,
                                                     LocalTime horaInicio, LocalTime horaFin) {
        validarRango(horaInicio, horaFin);
        List<AgendaResponseDTO> conflictos = iAgendaRepository
                .findConflictos(espacioId, fecha, horaInicio, horaFin, null)
                .stream().map(AgendaMapper::mapToAgendaResponseDTO).toList();
        return DisponibilidadDTO.builder().disponible(conflictos.isEmpty()).conflictos(conflictos).build();
    }

    @Override
    @Transactional
    public AgendaResponseDTO actualizarPorEvento(Long eventoId, AgendaUpdateDTO request) {
        Agenda agenda = getAgendaActivaOrThrow(eventoId);
        Long espacioId = request.getEspacioId() != null ? request.getEspacioId() : agenda.getEspacioId();
        LocalDate fecha = request.getFecha() != null ? request.getFecha() : agenda.getFecha();
        LocalTime horaInicio = request.getHoraInicio() != null ? request.getHoraInicio() : agenda.getHoraInicio();
        LocalTime horaFin = request.getHoraFin() != null ? request.getHoraFin() : agenda.getHoraFin();

        validarRango(horaInicio, horaFin);
        if (!espacioId.equals(agenda.getEspacioId())) {
            validarEspacio(espacioId);
        }
        validarSinConflictos(espacioId, fecha, horaInicio, horaFin, eventoId);

        agenda.setEspacioId(espacioId);
        agenda.setFecha(fecha);
        agenda.setHoraInicio(horaInicio);
        agenda.setHoraFin(horaFin);
        agenda.setEstadoDisponibilidad(EstadoDisponibilidad.OCUPADO);
        log.info("Agenda del evento {} actualizada", eventoId);
        return AgendaMapper.mapToAgendaResponseDTO(iAgendaRepository.save(agenda));
    }

    @Override
    @Transactional
    public void liberarPorEvento(Long eventoId) {
        Agenda agenda = getAgendaActivaOrThrow(eventoId);
        agenda.setEstadoDisponibilidad(EstadoDisponibilidad.DISPONIBLE);
        agenda.setEstatus(0);
        iAgendaRepository.save(agenda);
        log.info("Espacio liberado para el evento {}", eventoId);
    }

    private Agenda getAgendaActivaOrThrow(Long eventoId) {
        return iAgendaRepository.findByEventoId(eventoId)
                .filter(a -> a.getEstatus() == 1)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "El evento " + eventoId + " no tiene agenda"));
    }

    private void validarRango(LocalTime horaInicio, LocalTime horaFin) {
        if (!horaFin.isAfter(horaInicio)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "horaFin debe ser posterior a horaInicio");
        }
    }

    private void validarSinConflictos(Long espacioId, LocalDate fecha, LocalTime horaInicio,
                                      LocalTime horaFin, Long eventoId) {
        List<Agenda> conflictos = iAgendaRepository.findConflictos(espacioId, fecha, horaInicio, horaFin, eventoId);
        if (!conflictos.isEmpty()) {
            Agenda c = conflictos.get(0);
            log.warn("Traslape en espacio {} el {} con el evento {}", espacioId, fecha, c.getEventoId());
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "El espacio " + espacioId + " ya esta ocupado el " + fecha + " de " + c.getHoraInicio()
                            + " a " + c.getHoraFin() + " (evento " + c.getEventoId() + ")");
        }
    }

    /** Fallar fuerte al escribir: el espacio debe existir, estar activo y disponible. */
    private void validarEspacio(Long espacioId) {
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
    }
}
