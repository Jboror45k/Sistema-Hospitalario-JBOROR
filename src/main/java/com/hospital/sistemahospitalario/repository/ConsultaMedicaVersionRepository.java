package com.hospital.sistemahospitalario.repository;

import com.hospital.sistemahospitalario.model.ConsultaMedicaVersion;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * =========================================================
 * REPOSITORY: ConsultaMedicaVersion
 * =========================================================
 *
 * CU-08: Consulta Médica.
 *
 * RNF-026:
 * Mantiene el historial de versiones clínicas
 * de cada consulta médica.
 *
 * Permite:
 *
 * - Guardar una nueva versión.
 * - Obtener la última versión registrada.
 * - Obtener todo el historial de una consulta.
 *
 * IMPORTANTE:
 *
 * Las versiones NO deben actualizarse ni reutilizarse.
 * Cada modificación clínica genera un registro nuevo.
 *
 * =========================================================
 */
@Repository
public interface ConsultaMedicaVersionRepository
        extends JpaRepository<ConsultaMedicaVersion, Long> {

    // =====================================================
    // ÚLTIMA VERSIÓN
    // =====================================================

    /**
     * Obtiene la versión más reciente
     * de una consulta médica.
     *
     * Ejemplo:
     *
     * 1
     * 2
     * 3
     *
     * devuelve:
     *
     * 3
     */
    Optional<ConsultaMedicaVersion>
    findTopByConsultaMedicaIdConsultaMedicaOrderByNumeroVersionDesc(
            Long idConsultaMedica
    );

    // =====================================================
    // HISTORIAL COMPLETO
    // =====================================================

    /**
     * Recupera todas las versiones de una consulta
     * en orden cronológico de versión.
     */
    List<ConsultaMedicaVersion>
    findByConsultaMedicaIdConsultaMedicaOrderByNumeroVersionAsc(
            Long idConsultaMedica
    );

    // =====================================================
    // VERIFICAR SI YA EXISTEN VERSIONES
    // =====================================================

    /**
     * Comprueba si la consulta ya posee
     * historial clínico registrado.
     */
    boolean existsByConsultaMedicaIdConsultaMedica(
            Long idConsultaMedica
    );
}