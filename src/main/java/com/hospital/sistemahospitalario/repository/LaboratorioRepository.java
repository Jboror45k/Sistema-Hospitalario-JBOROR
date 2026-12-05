
package com.hospital.sistemahospitalario.repository;

import com.hospital.sistemahospitalario.model.Laboratorio;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * =========================================================
 * CU-14 - REPOSITORY: LABORATORIOS
 * =========================================================
 *
 * Permite consultar y administrar los laboratorios
 * registrados en el Sistema Hospitalario Jboror.
 *
 * FUNCIONALIDADES:
 *
 * - Listar laboratorios.
 * - Buscar por nombre.
 * - Filtrar activos e inactivos.
 * - Consultar con paginación.
 * - Validar nombres duplicados.
 * - Obtener laboratorios activos.
 *
 * Las reglas de seguridad y auditoría
 * se implementarán desde el Service.
 *
 * =========================================================
 */
@Repository
public interface LaboratorioRepository
        extends JpaRepository<Laboratorio, Long> {

    // =====================================================
    // LISTAR LABORATORIOS ACTIVOS
    // =====================================================

    List<Laboratorio> findByEstadoTrueOrderByNombreAsc();

    // =====================================================
    // VALIDAR NOMBRE DUPLICADO ENTRE ACTIVOS
    // =====================================================

    boolean existsByNombreIgnoreCaseAndEstadoTrue(
            String nombre
    );

    // =====================================================
    // VALIDAR DUPLICADO AL EDITAR
    // =====================================================

    boolean existsByNombreIgnoreCaseAndEstadoTrueAndIdLaboratorioNot(
            String nombre,
            Long idLaboratorio
    );

    // =====================================================
    // BUSCAR PARA MANTENIMIENTO
    // =====================================================
    //
    // Permite:
    //
    // - Buscar parcialmente por nombre.
    // - Filtrar por estado.
    // - Aplicar paginación.
    //
    // CORRECCIÓN:
    //
    // - Se evita CONCAT sobre el parámetro.
    // - Se evita LOWER sobre el parámetro.
    // - El Service preparará el texto de búsqueda.
    // - Se utilizan condiciones independientes para
    //   controlar los filtros opcionales.
    //
    // =====================================================

    @Query("""
            SELECT l
            FROM Laboratorio l
            WHERE (
                :filtrarNombre = false
                OR LOWER(l.nombre) LIKE :nombre
            )
            AND (
                :filtrarEstado = false
                OR l.estado = :estado
            )
            """)
    Page<Laboratorio> buscarParaMantenimiento(
            @Param("nombre") String nombre,
            @Param("estado") Boolean estado,
            @Param("filtrarNombre") boolean filtrarNombre,
            @Param("filtrarEstado") boolean filtrarEstado,
            Pageable pageable
    );
}
