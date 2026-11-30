package com.eventoitch.agenda;

import com.eventoitch.agenda.client.EspacioClient;
import com.eventoitch.agenda.dto.AgendaFiltroDTO;
import com.eventoitch.agenda.dto.AgendaRequestDTO;
import com.eventoitch.agenda.dto.AgendaUpdateDTO;
import com.eventoitch.agenda.dto.EspacioDTO;
import com.eventoitch.agenda.entity.Agenda;
import com.eventoitch.agenda.repository.IAgendaRepository;
import com.eventoitch.agenda.repository.BloqueoEspacioRepository;
import com.eventoitch.agenda.service.impl.AgendaServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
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
    @Mock
    private BloqueoEspacioRepository bloqueoRepository;

    private AgendaServiceImpl service;
    private AgendaRequestDTO request;

    @BeforeEach
    void setUp() {
        service = new AgendaServiceImpl(repository, espacioClient, bloqueoRepository);
        request = AgendaRequestDTO.builder().eventoId(1L).tituloEvento("Torneo").espacioId(10L)
                .fechaInicio(LocalDate.of(2026, 11, 5)).fechaFin(LocalDate.of(2026, 11, 6))
                .horaInicio(LocalTime.of(10, 0)).horaFin(LocalTime.of(12, 0)).build();
    }

    private Agenda agendaActiva() {
        Agenda a = new Agenda();
        a.setIdAgenda(5L);
        a.setEventoId(1L);
        a.setEspacioId(10L);
        a.setFechaInicio(LocalDate.of(2026, 11, 5));
        a.setFechaFin(LocalDate.of(2026, 11, 6));
        a.setHoraInicio(LocalTime.of(10, 0));
        a.setHoraFin(LocalTime.of(12, 0));
        a.setEstatus(1);
        return a;
    }

    @Test
    void reservarGuardaCuandoNoHayConflictos() {
        when(espacioClient.getEspacioById(10L)).thenReturn(new EspacioDTO(10L, "Auditorio", "DISPONIBLE", 1, true));
        when(repository.findConflictos(eq(10L), any(), any(), any(), any(), isNull())).thenReturn(List.of());
        when(repository.save(any(Agenda.class))).thenAnswer(i -> i.getArgument(0));

        var response = service.reservar(request);

        assertEquals(10L, response.getEspacioId());
        assertEquals("Auditorio", response.getNombreEspacio());
        assertEquals("Torneo", response.getTituloEvento());
        assertEquals(LocalDate.of(2026, 11, 6), response.getFechaFin());
        assertEquals(1, response.getEstatus());
    }

    @Test
    void reservarSinFechaFinDuraUnDia() {
        request.setFechaFin(null);
        when(espacioClient.getEspacioById(10L)).thenReturn(new EspacioDTO(10L, "Auditorio", "DISPONIBLE", 1, true));
        when(repository.findConflictos(eq(10L), any(), any(), any(), any(), isNull())).thenReturn(List.of());
        when(repository.save(any(Agenda.class))).thenAnswer(i -> i.getArgument(0));

        var response = service.reservar(request);

        assertEquals(response.getFechaInicio(), response.getFechaFin());
    }

    @Test
    void elMismoEventoPuedeTenerVariasAgendas() {
        when(espacioClient.getEspacioById(10L)).thenReturn(new EspacioDTO(10L, "Auditorio", "DISPONIBLE", 1, true));
        when(repository.findConflictos(eq(10L), any(), any(), any(), any(), isNull())).thenReturn(List.of());
        when(repository.save(any(Agenda.class))).thenAnswer(i -> i.getArgument(0));

        service.reservar(request);
        request.setFechaInicio(LocalDate.of(2027, 3, 10));
        request.setFechaFin(LocalDate.of(2027, 3, 10));
        service.reservar(request);

        verify(repository, times(2)).save(any(Agenda.class));
    }

    @Test
    void reservarConTraslapeResponde409() {
        when(espacioClient.getEspacioById(10L)).thenReturn(new EspacioDTO(10L, "Auditorio", "DISPONIBLE", 1, true));
        Agenda otra = agendaActiva();
        otra.setEventoId(2L);
        when(repository.findConflictos(eq(10L), any(), any(), any(), any(), isNull())).thenReturn(List.of(otra));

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
    void reservarConFechaFinAnteriorResponde400() {
        request.setFechaFin(LocalDate.of(2026, 11, 1));

        var ex = assertThrows(ResponseStatusException.class, () -> service.reservar(request));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void actualizarSoloElInicioConservaLaDuracion() {
        when(repository.findById(5L)).thenReturn(Optional.of(agendaActiva()));
        when(repository.findConflictos(eq(10L), any(), any(), any(), any(), eq(5L))).thenReturn(List.of());
        when(repository.save(any(Agenda.class))).thenAnswer(i -> i.getArgument(0));

        var response = service.actualizar(5L, AgendaUpdateDTO.builder().fechaInicio(LocalDate.of(2026, 12, 1)).build());

        assertEquals(LocalDate.of(2026, 12, 2), response.getFechaFin());
    }

    @Test
    void actualizarNoChocaConSuPropiaAgenda() {
        when(repository.findById(5L)).thenReturn(Optional.of(agendaActiva()));
        when(repository.findConflictos(eq(10L), any(), any(), any(), any(), eq(5L))).thenReturn(List.of());
        when(repository.save(any(Agenda.class))).thenAnswer(i -> i.getArgument(0));

        service.actualizar(5L, AgendaUpdateDTO.builder().horaFin(LocalTime.of(13, 0)).build());

        verify(repository).findConflictos(eq(10L), any(), any(), any(), any(), eq(5L));
    }

    @Test
    void liberarPorEventoLiberaTodasSusAgendas() {
        when(repository.findByEventoIdAndEstatusOrderByFechaInicioAscHoraInicioAsc(1L, 1))
                .thenReturn(List.of(agendaActiva(), agendaActiva()));

        service.liberarPorEvento(1L);

        verify(repository, times(2)).save(argThat(a -> a.getEstatus() == 0));
    }

    @Test
    void liberarPorEventoSinAgendaResponde404() {
        when(repository.findByEventoIdAndEstatusOrderByFechaInicioAscHoraInicioAsc(1L, 1)).thenReturn(List.of());

        var ex = assertThrows(ResponseStatusException.class, () -> service.liberarPorEvento(1L));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void buscarConRangoDeFechasInvertidoResponde400() {
        var filtro = AgendaFiltroDTO.builder().fechaDesde(LocalDate.of(2026, 12, 1))
                .fechaHasta(LocalDate.of(2026, 11, 1)).build();

        var ex = assertThrows(ResponseStatusException.class, () -> service.buscar(filtro));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void buscarConsultaElRepositorioConLosFiltros() {
        when(repository.findAll(ArgumentMatchersSpec.any(), any(Sort.class))).thenReturn(List.of(agendaActiva()));

        var resultado = service.buscar(AgendaFiltroDTO.builder().evento("torneo").espacio("audit")
                .fecha(LocalDate.of(2026, 11, 5)).horaDesde(LocalTime.of(9, 0)).horaHasta(LocalTime.of(11, 0)).build());

        assertEquals(1, resultado.size());
    }

    @Test
    void disponibilidadSinConflictosEsTrue() {
        when(repository.findConflictos(eq(10L), any(), any(), any(), any(), isNull())).thenReturn(List.of());

        var response = service.consultarDisponibilidad(10L, request.getFechaInicio(), null,
                request.getHoraInicio(), request.getHoraFin());

        assertTrue(response.isDisponible());
    }

    @Test
    void ocupacionRepartePorDiaLasReservasDeVariosDiasDentroDelRango() {
        Agenda a = agendaActiva();          // 5 y 6 de noviembre, 10:00-12:00
        a.setTituloEvento("Torneo");
        Agenda b = agendaActiva();          // solo el 6, mas temprano
        b.setIdAgenda(6L);
        b.setFechaInicio(LocalDate.of(2026, 11, 6));
        b.setHoraInicio(LocalTime.of(8, 0));
        b.setHoraFin(LocalTime.of(9, 0));
        when(repository.findOcupadas(10L, LocalDate.of(2026, 11, 6), LocalDate.of(2026, 11, 7), null))
                .thenReturn(List.of(a, b));

        var r = service.ocupacionEspacio(10L, LocalDate.of(2026, 11, 6), LocalDate.of(2026, 11, 7), null);

        assertEquals(1, r.dias().size());                                   // se recorta al rango pedido: solo el 6
        assertEquals(LocalDate.of(2026, 11, 6), r.dias().get(0).fecha());
        assertEquals(LocalTime.of(8, 0), r.dias().get(0).franjas().get(0).horaInicio());   // ordenadas por hora
        assertEquals(2, r.dias().get(0).franjas().size());
    }

    @Test
    void ocupacionSinReservasDevuelveDiasVacios() {
        when(repository.findOcupadas(eq(10L), any(), any(), isNull())).thenReturn(List.of());

        var r = service.ocupacionEspacio(10L, LocalDate.of(2026, 11, 6), null, null);

        assertTrue(r.dias().isEmpty());
        assertEquals(LocalDate.of(2026, 12, 6), r.hasta());                 // por defecto 30 dias despues
    }

    @Test
    void ocupacionConRangoInvertidoOMuyGrandeResponde400() {
        var invertido = assertThrows(ResponseStatusException.class, () -> service.ocupacionEspacio(
                10L, LocalDate.of(2026, 11, 6), LocalDate.of(2026, 11, 1), null));
        var enorme = assertThrows(ResponseStatusException.class, () -> service.ocupacionEspacio(
                10L, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), null));
        assertEquals(HttpStatus.BAD_REQUEST, invertido.getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST, enorme.getStatusCode());
    }

    @Test
    void reservarReutilizaElEspacioEnCacheEntreReservas() {
        when(espacioClient.getEspacioById(10L)).thenReturn(new EspacioDTO(10L, "Auditorio", "DISPONIBLE", 1, true));
        when(repository.findConflictos(eq(10L), any(), any(), any(), any(), isNull())).thenReturn(List.of());
        when(repository.save(any(Agenda.class))).thenAnswer(i -> i.getArgument(0));

        service.reservar(request);
        service.reservar(request);

        verify(espacioClient, times(1)).getEspacioById(10L);
    }

    @Test
    void bloqueaElEspacioAntesDeRevisarTraslapes() {
        when(espacioClient.getEspacioById(10L)).thenReturn(new EspacioDTO(10L, "Auditorio", "DISPONIBLE", 1, true));
        when(repository.save(any(Agenda.class))).thenAnswer(i -> i.getArgument(0));

        service.reservar(request);

        var orden = inOrder(bloqueoRepository, repository);
        orden.verify(bloqueoRepository).asegurarFila(10L);
        orden.verify(bloqueoRepository).bloquear(10L);
        orden.verify(repository).findConflictos(eq(10L), any(), any(), any(), any(), isNull());
        orden.verify(repository).save(any(Agenda.class));
    }

    @Test
    void mandaPermiteReservasYNoElNombreDelEstado() {
        when(espacioClient.getEspacioById(10L)).thenReturn(new EspacioDTO(10L, "Auditorio", "Activo", 1, true));
        when(repository.save(any(Agenda.class))).thenAnswer(i -> i.getArgument(0));

        assertDoesNotThrow(() -> service.reservar(request));
    }

    @Test
    void espacioQueNoPermiteReservasResponde409() {
        when(espacioClient.getEspacioById(10L)).thenReturn(new EspacioDTO(10L, "Auditorio", "DISPONIBLE", 1, false));

        var ex = assertThrows(ResponseStatusException.class, () -> service.reservar(request));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(repository, never()).save(any());
    }

    @Test
    void sinPermiteReservasSeUsaElNombreDelEstado() {
        when(espacioClient.getEspacioById(10L)).thenReturn(new EspacioDTO(10L, "Auditorio", "MANTENIMIENTO", 1, null));

        var ex = assertThrows(ResponseStatusException.class, () -> service.reservar(request));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    @Test
    void reservarDeNuevoUnaReservaDadaDeBajaLaReactiva() {
        when(espacioClient.getEspacioById(10L)).thenReturn(new EspacioDTO(10L, "Auditorio", "DISPONIBLE", 1, true));
        Agenda baja = agendaActiva();
        baja.setEstatus(0);
        when(repository.findFirstByEventoIdAndEspacioIdAndFechaInicioAndFechaFinAndHoraInicioAndHoraFinAndEstatus(
                1L, 10L, request.getFechaInicio(), request.getFechaFin(), request.getHoraInicio(),
                request.getHoraFin(), 0)).thenReturn(Optional.of(baja));
        when(repository.save(any(Agenda.class))).thenAnswer(i -> i.getArgument(0));

        var response = service.reservar(request);

        assertEquals(5L, response.getIdAgenda());
        assertEquals(1, response.getEstatus());
    }

    /** Evita el choque de nombres entre ArgumentMatchers.any() generico y el tipo Specification. */
    private static final class ArgumentMatchersSpec {
        @SuppressWarnings("unchecked")
        static Specification<Agenda> any() {
            return org.mockito.ArgumentMatchers.any(Specification.class);
        }
    }
}
