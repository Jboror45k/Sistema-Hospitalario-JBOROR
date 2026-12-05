package com.hospital.sistemahospitalario.repository;

import com.hospital.sistemahospitalario.model.Cita;
import com.hospital.sistemahospitalario.model.EstadoCitaCatalogo;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * =========================================================
 * CU-14 - REPOSITORY: ESTADOS DE CITA
 * =========================================================
 *
 * Permite consultar el catálogo administrativo
 * de los estados utilizados por las citas.
 *
 * IMPORTANTE:
 *
 * - No modifica los estados de Cita.java.
 * - No altera las transiciones del proceso médico.
 * - No permite crear nuevos valores en el enum.
 *
 * Las validaciones de seguridad y auditoría
 * se realizarán desde el Service.
 *
 * =========================================================
 */
@Repository
public interface EstadoCitaCatalogoRepository
        extends JpaRepository<EstadoCitaCatalogo, Long> {

    // =====================================================
    // CONSULTAR POR CÓDIGO
    // =====================================================

    Optional<EstadoCitaCatalogo> findByCodigo(
            Cita.EstadoCita codigo
    );

    // =====================================================
    // VALIDAR CÓDIGO DUPLICADO
    // =====================================================

    boolean existsByCodigo(
            Cita.EstadoCita codigo
    );

    // =====================================================
    // VALIDAR NOMBRE DUPLICADO
    // =====================================================

    boolean existsByNombreIgnoreCase(
            String nombre
    );

    // =====================================================
    // VALIDAR NOMBRE DUPLICADO AL EDITAR
    // =====================================================

    boolean existsByNombreIgnoreCaseAndIdEstadoCitaNot(
            String nombre,
            Long idEstadoCita
    );

    // =====================================================
    // LISTAR ESTADOS ORDENADOS
    // =====================================================

    List<EstadoCitaCatalogo> findAllByOrderByNombreAsc();
}