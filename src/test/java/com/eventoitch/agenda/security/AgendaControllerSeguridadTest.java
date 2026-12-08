package com.eventoitch.agenda.security;

import com.eventoitch.agenda.controller.AgendaController;
import com.eventoitch.agenda.exception.GlobalExceptionHandler;
import com.eventoitch.agenda.service.AgendaService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Las fechas y lugares de los eventos son publicos: el catalogo del front sin sesion los pide a
 * ms-eventos, que a su vez los pide aqui sin token que reenviar. Lo demas sigue pidiendo token.
 */
@WebMvcTest(controllers = AgendaController.class)
@Import({SecurityConfig.class, ManejadorErroresSeguridad.class, GlobalExceptionHandler.class})
@TestPropertySource(properties = "seguridad.jwt.secreto=secreto-de-pruebas-con-al-menos-treinta-y-dos-caracteres")
class AgendaControllerSeguridadTest {

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private AgendaService agendaService;

    @Test
    void lasProgramacionesSeConsultanSinSesion() throws Exception {
        mvc.perform(get("/api/agenda/buscar")).andExpect(status().isOk());
        mvc.perform(get("/api/agenda/evento/5")).andExpect(status().isOk());
        mvc.perform(get("/api/agenda/7")).andExpect(status().isOk());
    }

    @Test
    void ocupacionYDisponibilidadSiguenRequiriendoSesion() throws Exception {
        mvc.perform(get("/api/agenda/espacio/1/ocupacion")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/agenda/disponibilidad")).andExpect(status().isUnauthorized());
    }

    @Test
    void sinSesionNoSeEscribe() throws Exception {
        mvc.perform(post("/api/agenda/reservar").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/agenda/7")).andExpect(status().isUnauthorized());
    }

    @Test
    void soloGestoresEscriben() throws Exception {
        for (String rol : new String[]{"ESTUDIANTE", "INVITADO", "DOCENTE"}) {
            mvc.perform(delete("/api/agenda/7").with(conRol(rol))).andExpect(status().isForbidden());
        }
        for (String rol : new String[]{"ORGANIZADOR", "ADMINISTRADOR"}) {
            mvc.perform(delete("/api/agenda/7").with(conRol(rol))).andExpect(status().is2xxSuccessful());
        }
    }

    private static RequestPostProcessor conRol(String rol) {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_" + rol));
    }
}
