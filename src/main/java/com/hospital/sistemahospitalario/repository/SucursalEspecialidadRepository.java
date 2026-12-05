package com.hospital.sistemahospitalario.repository;

import com.hospital.sistemahospitalario.model.SucursalEspecialidad;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * =========================================================
 * REPOSITORY: SucursalEspecialidad
 * =========================================================
 *
 * CU-13 - Configuración de Sedes y Especialidades.
 *
 * Permite administrar las relaciones existentes entre:
 *
 * - Sucursal.
 * - Especialidad.
 *
 * Incluye soporte para:
 *
 * - listado paginado;
 * - búsqueda por ID;
 * - validación de duplicados;
 * - validación de asignaciones activas;
 * - reactivación de asignaciones anteriores.
 *
 * =========================================================
 */
@Repository
public interface SucursalEspecialidadRepository
        extends JpaRepository<SucursalEspecialidad, Long> {


    /**
     * =====================================================
     * LISTAR TODAS
     * =====================================================
     *
     * Carga también la sucursal y especialidad asociadas
     * para evitar problemas al mostrar la tabla.
     */
    @Override
    @EntityGraph(
            attributePaths = {
                    "sucursal",
                    "especialidad"
            }
    )
    Page<SucursalEspecialidad> findAll(
            Pageable pageable
    );


    /**
     * =====================================================
     * BUSCAR POR ID
     * =====================================================
     *
     * Recupera la relación junto con sus catálogos.
     */
    @EntityGraph(
            attributePaths = {
                    "sucursal",
                    "especialidad"
            }
    )
    Optional<SucursalEspecialidad>
    findByIdSucursalEspecialidad(
            Long idSucursalEspecialidad
    );


    /**
     * =====================================================
     * BUSCAR POR SUCURSAL + ESPECIALIDAD
     * =====================================================
     *
     * Esta consulta permite detectar si la relación ya
     * existe, independientemente de que esté activa
     * o inactiva.
     *
     * Si existe inactiva, posteriormente podremos
     * reactivarla en lugar de crear un duplicado.
     */
    @EntityGraph(
            attributePaths = {
                    "sucursal",
                    "especialidad"
            }
    )
    Optional<SucursalEspecialidad>
    findBySucursalIdSucursalAndEspecialidadIdEspecialidad(
            Long idSucursal,
            Long idEspecialidad
    );


    /**
     * =====================================================
     * VALIDAR ASIGNACIÓN ACTIVA
     * =====================================================
     *
     * Se utilizará posteriormente en CU-03 para comprobar
     * que una especialidad continúe habilitada dentro
     * de una sucursal.
     */
    boolean
    existsBySucursalIdSucursalAndEspecialidadIdEspecialidadAndEstadoTrue(
            Long idSucursal,
            Long idEspecialidad
    );


    /**
     * =====================================================
     * FILTRO POR ID
     * =====================================================
     *
     * CU-13 permite filtrar el listado mediante el ID
     * de la asignación.
     *
     * Se utiliza Page para conservar la misma estructura
     * de paginación incluso cuando se realiza una búsqueda.
     */
    @EntityGraph(
            attributePaths = {
                    "sucursal",
                    "especialidad"
            }
    )
    Page<SucursalEspecialidad>
    findByIdSucursalEspecialidad(
            Long idSucursalEspecialidad,
            Pageable pageable
    );
}