package com.hospital.sistemahospitalario.repository;

import com.hospital.sistemahospitalario.model.DocumentoCita;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * =========================================================
 * REPOSITORIO: DocumentoCita
 * =========================================================
 *
 * CU-03 - Agendar Citas.
 *
 * Permite realizar operaciones de persistencia sobre los
 * documentos adjuntos asociados a una cita médica.
 *
 * Spring Data JPA implementa automáticamente las operaciones
 * básicas:
 *
 * - save(...)
 * - findById(...)
 * - findAll()
 * - delete(...)
 * - existsById(...)
 *
 * =========================================================
 */
@Repository
public interface DocumentoCitaRepository
        extends JpaRepository<DocumentoCita, Long> {

    /**
     * =====================================================
     * BUSCAR DOCUMENTOS POR CITA
     * =====================================================
     *
     * Retorna todos los documentos asociados a una cita.
     */
    List<DocumentoCita> findByCita_IdCita(
            Long idCita
    );


    /**
     * =====================================================
     * VERIFICAR DOCUMENTOS POR CITA
     * =====================================================
     *
     * Permite saber si una cita tiene al menos un documento
     * adjunto.
     */
    boolean existsByCita_IdCita(
            Long idCita
    );
}