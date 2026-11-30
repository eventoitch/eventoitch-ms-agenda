package com.eventoitch.agenda.service.impl;

import com.eventoitch.agenda.client.EspacioClient;
import com.eventoitch.agenda.dto.*;
import com.eventoitch.agenda.entity.Agenda;
import com.eventoitch.agenda.entity.EstadoDisponibilidad;
import com.eventoitch.agenda.mapper.AgendaMapper;
import com.eventoitch.agenda.repository.AgendaSpecs;
import com.eventoitch.agenda.repository.IAgendaRepository;
import com.eventoitch.agenda.repository.BloqueoEspacioRepository;
import com.eventoitch.agenda.service.AgendaService;
import com.eventoitch.agenda.util.TtlCache;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Primary;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Primary
@Slf4j
@Service
@RequiredArgsConstructor
public class AgendaServiceImpl implements AgendaService {

    private final IAgendaRepository iAgendaRepository;
    private final EspacioClient espacioClient;
    private final BloqueoEspacioRepository bloqueoRepository;

    /** Los datos de un espacio casi no cambian: se reutilizan 30 s para no consultar Espacios en cada reserva. */
    private final TtlCache<Long, EspacioDTO> cacheEspacios = new TtlCache<>(30_000);
    private static final int MAX_DIAS_OCUPACION = 92;

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AgendaResponseDTO reservar(AgendaRequestDTO request) {
        log.info("Reservando espacio {} para evento {}", request.getEspacioId(), request.getEventoId());
        LocalDate fechaFin = request.getFechaFin() != null ? request.getFechaFin() : request.getFechaInicio();
        validarRangos(request.getFechaInicio(), fechaFin, request.getHoraInicio(), request.getHoraFin());
        EspacioDTO espacio = validarEspacio(request.getEspacioId());
        bloquearEspacio(request.getEspacioId());
        validarSinConflictos(request.getEspacioId(), request.getFechaInicio(), fechaFin,
                request.getHoraInicio(), request.getHoraFin(), null);

        Agenda agenda = iAgendaRepository
                .findFirstByEventoIdAndEspacioIdAndFechaInicioAndFechaFinAndHoraInicioAndHoraFinAndEstatus(
                        request.getEventoId(), request.getEspacioId(), request.getFechaInicio(), fechaFin,
                        request.getHoraInicio(), request.getHoraFin(), 0)
                .orElseGet(Agenda::new);
        AgendaMapper.applyRequest(agenda, request);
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
    public OcupacionEspacioDTO ocupacionEspacio(Long espacioId, LocalDate desde, LocalDate hasta, Long excluirAgendaId) {
        LocalDate ini = desde != null ? desde : LocalDate.now();
        LocalDate fin = hasta != null ? hasta : ini.plusDays(30);
        if (fin.isBefore(ini)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "hasta debe ser igual o posterior a desde");
        }
        if (ChronoUnit.DAYS.between(ini, fin) + 1 > MAX_DIAS_OCUPACION) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El rango no puede pasar de " + MAX_DIAS_OCUPACION + " dias");
        }
        List<Agenda> reservas = iAgendaRepository.findOcupadas(espacioId, ini, fin, excluirAgendaId);

        // Cada reserva se reparte en los dias que abarca dentro del rango pedido (mismo horario cada dia).
        Map<LocalDate, List<OcupacionEspacioDTO.Franja>> porDia = new TreeMap<>();
        for (Agenda a : reservas) {
            LocalDate d = a.getFechaInicio().isBefore(ini) ? ini : a.getFechaInicio();
            LocalDate ultimo = a.getFechaFin().isAfter(fin) ? fin : a.getFechaFin();
            for (; !d.isAfter(ultimo); d = d.plusDays(1)) {
                porDia.computeIfAbsent(d, k -> new ArrayList<>()).add(new OcupacionEspacioDTO.Franja(
                        a.getIdAgenda(), a.getEventoId(), a.getTituloEvento(), a.getHoraInicio(), a.getHoraFin()));
            }
        }
        List<OcupacionEspacioDTO.Dia> dias = porDia.entrySet().stream()
                .map(e -> new OcupacionEspacioDTO.Dia(e.getKey(), e.getValue().stream()
                        .sorted(java.util.Comparator.comparing(OcupacionEspacioDTO.Franja::horaInicio)).toList()))
                .toList();
        String nombre = reservas.isEmpty() ? null : reservas.get(0).getNombreEspacio();
        return new OcupacionEspacioDTO(espacioId, nombre, ini, fin, dias);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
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
        bloquearEspacio(espacioId);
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

    /** Debe tomarse antes de revisar traslapes: sin el, dos reservas simultaneas ven el espacio libre. */
    private void bloquearEspacio(Long espacioId) {
        bloqueoRepository.asegurarFila(espacioId);
        bloqueoRepository.bloquear(espacioId);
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
            espacio = cacheEspacios.get(espacioId, () -> espacioClient.getEspacioById(espacioId));
        } catch (FeignException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Espacio no encontrado: " + espacioId);
        } catch (FeignException e) {
            log.error("Error consultando Espacios: {}", e.getMessage());
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "El servicio de Espacios no responde");
        }
        if (espacio.getEstatus() != null && espacio.getEstatus() == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Espacio inactivo: " + espacioId);
        }
        // Los estados son un catalogo de Espacios: manda permiteReservas. El nombre solo se usa si no viene.
        boolean reservable = espacio.getPermiteReservas() != null ? espacio.getPermiteReservas()
                : espacio.getEstado() == null || "DISPONIBLE".equalsIgnoreCase(espacio.getEstado());
        if (!reservable) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "El espacio " + espacioId + " no esta disponible (" + espacio.getEstado() + ")");
        }
        return espacio;
    }
}
