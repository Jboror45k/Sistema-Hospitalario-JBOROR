
package com.hospital.sistemahospitalario.repository;

import com.hospital.sistemahospitalario.model.Rol;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * =========================================================
 * REPOSITORY: Rol
 * =========================================================
 * Permite realizar operaciones sobre la tabla
 * "roles" utilizando Spring Data JPA.
 *
 * No es necesario escribir consultas básicas como:
 * - Guardar
 * - Buscar
 * - Actualizar
 * - Eliminar
 *
 * JpaRepository las proporciona automáticamente.
 *
 * CU-14:
 * Consultas adicionales para el mantenimiento
 * del catálogo de roles del Sistema Hospitalario.
 *
 * =========================================================
 */
@Repository
public interface RolRepository extends JpaRepository<Rol, Long> {

    // =====================================================
    // CU-14 - BÚSQUEDA Y PAGINACIÓN
    // =====================================================

    /**
     * Busca roles por nombre, sin distinguir mayúsculas
     * de minúsculas, utilizando paginación.
     */
    Page<Rol> findByNombreRolContainingIgnoreCase(
            String nombreRol,
            Pageable pageable
    );

    // =====================================================
    // CU-14 - ROLES ACTIVOS
    // =====================================================

    /**
     * Obtiene únicamente los roles activos.
     */
    List<Rol> findByActivoTrueOrderByNombreRolAsc();

    // =====================================================
    // CU-14 - VALIDAR DUPLICADOS
    // =====================================================

    /**
     * Comprueba si existe un rol con ese nombre.
     */
    boolean existsByNombreRolIgnoreCase(
            String nombreRol
    );

    /**
     * Comprueba si otro rol tiene el mismo nombre.
     * Se utiliza durante la edición.
     */
    boolean existsByNombreRolIgnoreCaseAndIdRolNot(
            String nombreRol,
            Long idRol
    );
}
