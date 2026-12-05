
package com.hospital.sistemahospitalario.repository;

import com.hospital.sistemahospitalario.model.Medicamento;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * =========================================================
 * REPOSITORY: MedicamentoRepository
 * =========================================================
 *
 * Maneja el catálogo de medicamentos del sistema.
 *
 * Permite:
 *
 * - Listar medicamentos activos.
 * - Buscar por ID.
 * - Buscar por nombre.
 * - Validar nombres duplicados.
 * - Buscar medicamentos con filtros y paginación.
 * - Consultar medicamentos activos e inactivos.
 * - Validar duplicados durante la edición.
 *
 * Compatible con CU-08, CU-11 y CU-14.
 *
 * =========================================================
 */
@Repository
public interface MedicamentoRepository
        extends JpaRepository<Medicamento, Long> {

    // =====================================================
    // LISTAR ACTIVOS
    // =====================================================

    List<Medicamento>
    findByEstadoTrueOrderByNombreMedicamentoAsc();

    // =====================================================
    // BUSCAR ACTIVO POR ID
    // =====================================================

    Optional<Medicamento>
    findByIdMedicamentoAndEstadoTrue(
            Long idMedicamento
    );

    // =====================================================
    // BUSCAR POR NOMBRE
    // =====================================================

    Optional<Medicamento>
    findByNombreMedicamentoIgnoreCase(
            String nombreMedicamento
    );

    // =====================================================
    // VALIDAR DUPLICADO
    // =====================================================

    boolean existsByNombreMedicamentoIgnoreCase(
            String nombreMedicamento
    );

    // =====================================================
    // CU-14: LISTADO CON FILTROS Y PAGINACIÓN
    // =====================================================


    // =====================================================
    // CU-14: LISTADO CON FILTROS Y PAGINACIÓN
    // =====================================================

    @Query("""
            SELECT m
            FROM Medicamento m
            WHERE (
                LOWER(m.nombreMedicamento)
                    LIKE CONCAT('%', :busqueda, '%')
                OR LOWER(m.descripcion)
                    LIKE CONCAT('%', :busqueda, '%')
            )
            AND (
                :filtrarEstado = false
                OR m.estado = :estado
            )
            """)
    Page<Medicamento> buscarCatalogo(
            @Param("busqueda") String busqueda,
            @Param("estado") Boolean estado,
            @Param("filtrarEstado") boolean filtrarEstado,
            Pageable pageable
    );


    // =====================================================
    // CU-14: VALIDAR NOMBRE ACTIVO DUPLICADO
    // =====================================================

    boolean existsByNombreMedicamentoIgnoreCaseAndEstadoTrue(
            String nombreMedicamento
    );

    // =====================================================
    // CU-14: VALIDAR DUPLICADO EN EDICIÓN
    // =====================================================

    boolean existsByNombreMedicamentoIgnoreCaseAndEstadoTrueAndIdMedicamentoNot(
            String nombreMedicamento,
            Long idMedicamento
    );

    // =====================================================
    // CU-14: LISTAR TODOS ORDENADOS
    // =====================================================

    List<Medicamento>
    findAllByOrderByNombreMedicamentoAsc();
}
