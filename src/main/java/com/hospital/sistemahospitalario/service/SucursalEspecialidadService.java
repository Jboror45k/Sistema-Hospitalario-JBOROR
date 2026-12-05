package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.model.SucursalEspecialidad;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;

/**
 * =========================================================
 * SERVICE: SucursalEspecialidad
 * =========================================================
 *
 * CU-13 - Configuración de Sedes y Especialidades.
 *
 * Define las operaciones necesarias para administrar
 * las especialidades habilitadas dentro de cada sucursal.
 *
 * Responsabilidades principales:
 *
 * - Listar asignaciones.
 * - Filtrar por ID.
 * - Crear nuevas asignaciones.
 * - Evitar duplicados.
 * - Reactivar relaciones anteriores.
 * - Desactivar mediante borrado lógico.
 * - Verificar si una especialidad está habilitada
 *   dentro de una sucursal.
 *
 * =========================================================
 */
public interface SucursalEspecialidadService {


    /**
     * =====================================================
     * LISTAR ASIGNACIONES
     * =====================================================
     *
     * Obtiene las relaciones registradas utilizando
     * paginación.
     *
     * @param pageable configuración de paginación.
     * @return página de relaciones sucursal-especialidad.
     */
    Page<SucursalEspecialidad> listar(
            Pageable pageable
    );


    /**
     * =====================================================
     * FILTRAR POR ID
     * =====================================================
     *
     * Permite buscar una asignación específica mediante
     * su identificador manteniendo la estructura paginada.
     *
     * @param idSucursalEspecialidad identificador.
     * @param pageable configuración de paginación.
     * @return página con el resultado encontrado.
     */
    Page<SucursalEspecialidad> buscarPorId(
            Long idSucursalEspecialidad,
            Pageable pageable
    );


    /**
     * =====================================================
     * BUSCAR ASIGNACIÓN
     * =====================================================
     *
     * Recupera una relación mediante su identificador.
     *
     * @param idSucursalEspecialidad identificador.
     * @return relación encontrada, si existe.
     */
    Optional<SucursalEspecialidad> buscarPorId(
            Long idSucursalEspecialidad
    );


    /**
     * =====================================================
     * ASIGNAR ESPECIALIDAD A SUCURSAL
     * =====================================================
     *
     * Crea una nueva relación entre sucursal y especialidad.
     *
     * Reglas:
     *
     * - La sucursal es obligatoria.
     * - La especialidad es obligatoria.
     * - Ambas deben existir.
     * - Ambas deben estar activas.
     * - No puede existir la misma combinación activa.
     * - Si la combinación existe pero está inactiva,
     *   deberá ser reactivada en lugar de crear otra fila.
     *
     * @param idSucursal sucursal seleccionada.
     * @param idEspecialidad especialidad seleccionada.
     * @param idAdministrador administrador que realiza la acción.
     * @return relación creada o reactivada.
     */
    SucursalEspecialidad asignar(
            Long idSucursal,
            Long idEspecialidad,
            Long idAdministrador
    );


    /**
     * =====================================================
     * DESACTIVAR ASIGNACIÓN
     * =====================================================
     *
     * Realiza borrado lógico de la relación.
     *
     * @param idSucursalEspecialidad identificador.
     * @param idAdministrador administrador que realiza la acción.
     */
    void desactivar(
            Long idSucursalEspecialidad,
            Long idAdministrador
    );


    /**
     * =====================================================
     * REACTIVAR ASIGNACIÓN
     * =====================================================
     *
     * Permite habilitar nuevamente una asignación
     * previamente desactivada.
     *
     * @param idSucursalEspecialidad identificador.
     * @param idAdministrador administrador que realiza la acción.
     */
    void reactivar(
            Long idSucursalEspecialidad,
            Long idAdministrador
    );


    /**
     * =====================================================
     * VALIDAR DISPONIBILIDAD
     * =====================================================
     *
     * Se utilizará por CU-03 para comprobar que una
     * especialidad esté habilitada dentro de una sucursal.
     *
     * @param idSucursal sucursal.
     * @param idEspecialidad especialidad.
     * @return true si la relación está activa.
     */
    boolean estaActiva(
            Long idSucursal,
            Long idEspecialidad
    );
}