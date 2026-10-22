package com.eventoitch.agenda.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Builder
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class DisponibilidadDTO {

    private boolean disponible;
    private List<AgendaResponseDTO> conflictos;
}
