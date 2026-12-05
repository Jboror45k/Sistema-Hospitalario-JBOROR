
package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.model.Rol;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

/**
 * =========================================================
 * SERVICE: Rol
 * =========================================================
 * Define las operaciones para consultar y administrar
 * los roles del Sistema Hospitalario.
 *
 * =========================================================
 */
public interface RolService {

    /**
     * Obtiene todos los roles registrados.
     */
    List<Rol> listarTodos();

    /**
     * Busca un rol mediante su identificador.
     */
    Optional<Rol> buscarPorId(Long idRol);

    /**
     * Guarda un rol nuevo o actualiza uno existente.
     */
    Rol guardar(Rol rol);

    // =====================================================
    // CU-14 - MANTENIMIENTO DE ROLES
    // =====================================================

    /**
     * Lista los roles con paginación.
     */
    Page<Rol> listarPaginado(Pageable pageable);

    /**
     * Busca roles por nombre con paginación.
     */
    Page<Rol> buscarPorNombre(
            String nombre,
            Pageable pageable
    );

    /**
     * Lista únicamente los roles activos.
     */
    List<Rol> listarActivos();

    /**
     * Desactiva lógicamente un rol.
     */
    void desactivar(Long idRol);

    /**
     * Reactiva un rol inactivo.
     */
    void reactivar(Long idRol);
}
