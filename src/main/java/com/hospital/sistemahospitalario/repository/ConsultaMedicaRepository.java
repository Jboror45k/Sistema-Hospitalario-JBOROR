package com.hospital.sistemahospitalario.repository;

import com.hospital.sistemahospitalario.model.ConsultaMedica;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * =========================================================
 * REPOSITORY: Consulta Médica
 * =========================================================
 *
 * CU-08: Consulta Médica.
 *
 * Permite:
 *
 * - Guardar consultas médicas.
 * - Buscar la consulta asociada a una cita.
 * - Evitar consultas duplicadas para una misma cita.
 * - Recuperar los datos relacionados necesarios
 *   para mostrar el formulario clínico.
 *
 * =========================================================
 */
@Repository
public interface ConsultaMedicaRepository
        extends JpaRepository<ConsultaMedica, Long> {

    // =====================================================
    // BUSCAR CONSULTA POR CITA
    // =====================================================

    /**
     * Busca la consulta médica asociada a una cita.
     *
     * Carga también:
     *
     * - cita
     * - paciente
     * - médico
     * - sucursal
     * - especialidad
     *
     * para evitar consultas adicionales al mostrar
     * la información clínica.
     */
    @EntityGraph(
            attributePaths = {
                    "cita",
                    "cita.paciente",
                    "cita.medico",
                    "cita.sucursal",
                    "cita.especialidad",
                    "medico"
            }
    )
    Optional<ConsultaMedica> findByCitaIdCita(
            Long idCita
    );

    // =====================================================
    // EVITAR DUPLICADOS
    // =====================================================

    /**
     * Comprueba si una cita ya posee
     * una consulta médica registrada.
     */
    boolean existsByCitaIdCita(
            Long idCita
    );

    // =====================================================
    // BUSCAR CONSULTA POR ID
    // =====================================================

    /**
     * Recupera una consulta médica por su ID
     * cargando también sus relaciones principales.
     */
    @EntityGraph(
            attributePaths = {
                    "cita",
                    "cita.paciente",
                    "cita.medico",
                    "cita.sucursal",
                    "cita.especialidad",
                    "medico"
            }
    )
    Optional<ConsultaMedica> findByIdConsultaMedica(
            Long idConsultaMedica
    );
}