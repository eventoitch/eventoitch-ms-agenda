package com.eventoitch.agenda;

import com.eventoitch.agenda.client.EspacioClient;
import com.eventoitch.agenda.dto.AgendaRequestDTO;
import com.eventoitch.agenda.dto.EspacioDTO;
import com.eventoitch.agenda.entity.Agenda;
import com.eventoitch.agenda.repository.IAgendaRepository;
import com.eventoitch.agenda.service.impl.AgendaServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AgendaServiceImplTest {

    @Mock
    private IAgendaRepository repository;
    @Mock
    private EspacioClient espacioClient;

    private AgendaServiceImpl service;
    private AgendaRequestDTO request;

    @BeforeEach
    void setUp() {
        service = new AgendaServiceImpl(repository, espacioClient);
        request = AgendaRequestDTO.builder().eventoId(1L).espacioId(10L)
                .fecha(LocalDate.of(2026, 11, 5)).horaInicio(LocalTime.of(10, 0)).horaFin(LocalTime.of(12, 0)).build();
    }

    @Test
    void reservarGuardaCuandoNoHayConflictos() {
        when(espacioClient.getEspacioById(10L)).thenReturn(new EspacioDTO(10L, "Auditorio", "DISPONIBLE", 1));
        when(repository.findConflictos(eq(10L), any(), any(), any(), eq(1L))).thenReturn(List.of());
        when(repository.findByEventoId(1L)).thenReturn(Optional.empty());
        when(repository.save(any(Agenda.class))).thenAnswer(i -> i.getArgument(0));

        var response = service.reservar(request);

        assertEquals(10L, response.getEspacioId());
        assertEquals(1, response.getEstatus());
    }

    @Test
    void reservarConTraslapeResponde409() {
        when(espacioClient.getEspacioById(10L)).thenReturn(new EspacioDTO(10L, "Auditorio", "DISPONIBLE", 1));
        Agenda otra = new Agenda();
        otra.setEventoId(2L);
        otra.setHoraInicio(LocalTime.of(11, 0));
        otra.setHoraFin(LocalTime.of(13, 0));
        when(repository.findConflictos(eq(10L), any(), any(), any(), eq(1L))).thenReturn(List.of(otra));

        var ex = assertThrows(ResponseStatusException.class, () -> service.reservar(request));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(repository, never()).save(any());
    }

    @Test
    void reservarConHoraFinAnteriorResponde400() {
        request.setHoraFin(LocalTime.of(9, 0));

        var ex = assertThrows(ResponseStatusException.class, () -> service.reservar(request));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void reservarReactivaRegistroInactivoDelMismoEvento() {
        when(espacioClient.getEspacioById(10L)).thenReturn(new EspacioDTO(10L, "Auditorio", "DISPONIBLE", 1));
        when(repository.findConflictos(eq(10L), any(), any(), any(), eq(1L))).thenReturn(List.of());
        Agenda inactiva = new Agenda();
        inactiva.setIdAgenda(5L);
        inactiva.setEstatus(0);
        when(repository.findByEventoId(1L)).thenReturn(Optional.of(inactiva));
        when(repository.save(any(Agenda.class))).thenAnswer(i -> i.getArgument(0));

        var response = service.reservar(request);

        assertEquals(5L, response.getIdAgenda());
        assertEquals(1, response.getEstatus());
    }

    @Test
    void disponibilidadSinConflictosEsTrue() {
        when(repository.findConflictos(eq(10L), any(), any(), any(), isNull())).thenReturn(List.of());

        var response = service.consultarDisponibilidad(10L, request.getFecha(), request.getHoraInicio(), request.getHoraFin());

        assertTrue(response.isDisponible());
    }
}
