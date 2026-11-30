package com.eventoitch.agenda.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Una fila por espacio, usada solo como candado: bloquearla pone en fila las reservas del mismo espacio, aunque
 * lleguen a la vez o a instancias distintas.
 */
@Entity
@Table(name = "bloqueo_espacio")
@Getter
@NoArgsConstructor
public class BloqueoEspacio {

    @Id
    @Column(name = "espacioId")
    private Long espacioId;
}
