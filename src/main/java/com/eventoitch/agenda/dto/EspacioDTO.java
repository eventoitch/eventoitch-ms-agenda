package com.eventoitch.agenda.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** DTO espejo: solo los campos de Espacios que Agenda necesita. */
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class EspacioDTO {

    private Long id;
    private String nombre;
    private String estado;
    private Integer estatus;
    private Boolean permiteReservas;
}
