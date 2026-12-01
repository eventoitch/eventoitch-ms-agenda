package com.eventoitch.agenda.repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

/** Candado por espacio. Los dos metodos deben llamarse dentro de una transaccion. */
@Repository
public class BloqueoEspacioRepository {

    @PersistenceContext
    private EntityManager entityManager;

    /** Crear la fila sin fallar si ya existe se escribe distinto en cada motor: el perfil postgres la reemplaza. */
    @Value("${app.agenda.sql-asegurar-candado:INSERT INTO bloqueo_espacio (espacioId) VALUES (:espacioId) "
            + "ON DUPLICATE KEY UPDATE espacioId = espacioId}")
    private String sqlAsegurarFila;

    public void asegurarFila(Long espacioId) {
        entityManager.createNativeQuery(sqlAsegurarFila).setParameter("espacioId", espacioId).executeUpdate();
    }

    /** El candado dura hasta que termina la transaccion que lo toma. */
    public void bloquear(Long espacioId) {
        entityManager.createNativeQuery("SELECT espacioId FROM bloqueo_espacio WHERE espacioId = :espacioId FOR UPDATE")
                .setParameter("espacioId", espacioId).getResultList();
    }
}
