package com.eventoitch.agenda.repository;

import com.eventoitch.agenda.dto.AgendaFiltroDTO;
import com.eventoitch.agenda.entity.Agenda;
import org.springframework.data.jpa.domain.Specification;

public class AgendaSpecs {

    private AgendaSpecs() {
    }

    /** Agendas activas que cumplen todos los filtros que vengan informados. */
    public static Specification<Agenda> desde(AgendaFiltroDTO f) {
        Specification<Agenda> spec = (root, q, cb) -> cb.equal(root.get("estatus"), 1);

        if (f.getEventoId() != null) {
            spec = spec.and((r, q, cb) -> cb.equal(r.get("eventoId"), f.getEventoId()));
        }
        if (tiene(f.getEvento())) {
            spec = spec.and((r, q, cb) -> cb.like(cb.lower(r.get("tituloEvento")), like(f.getEvento())));
        }
        if (f.getEspacioId() != null) {
            spec = spec.and((r, q, cb) -> cb.equal(r.get("espacioId"), f.getEspacioId()));
        }
        if (tiene(f.getEspacio())) {
            spec = spec.and((r, q, cb) -> cb.like(cb.lower(r.get("nombreEspacio")), like(f.getEspacio())));
        }
        if (f.getFecha() != null) {
            spec = spec.and((r, q, cb) -> cb.and(
                    cb.lessThanOrEqualTo(r.get("fechaInicio"), f.getFecha()),
                    cb.greaterThanOrEqualTo(r.get("fechaFin"), f.getFecha())));
        }
        if (f.getFechaDesde() != null) {
            spec = spec.and((r, q, cb) -> cb.greaterThanOrEqualTo(r.get("fechaFin"), f.getFechaDesde()));
        }
        if (f.getFechaHasta() != null) {
            spec = spec.and((r, q, cb) -> cb.lessThanOrEqualTo(r.get("fechaInicio"), f.getFechaHasta()));
        }
        if (f.getHora() != null) {
            spec = spec.and((r, q, cb) -> cb.and(
                    cb.lessThanOrEqualTo(r.get("horaInicio"), f.getHora()),
                    cb.greaterThan(r.get("horaFin"), f.getHora())));
        }
        if (f.getHoraDesde() != null) {
            spec = spec.and((r, q, cb) -> cb.greaterThan(r.get("horaFin"), f.getHoraDesde()));
        }
        if (f.getHoraHasta() != null) {
            spec = spec.and((r, q, cb) -> cb.lessThan(r.get("horaInicio"), f.getHoraHasta()));
        }
        return spec;
    }

    private static boolean tiene(String texto) {
        return texto != null && !texto.isBlank();
    }

    private static String like(String texto) {
        return "%" + texto.trim().toLowerCase() + "%";
    }
}
