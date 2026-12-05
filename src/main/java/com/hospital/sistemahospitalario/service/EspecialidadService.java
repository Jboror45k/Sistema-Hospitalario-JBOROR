
package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.model.Especialidad;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

/**
 * =========================================================
 * SERVICE: Especialidad
 * =========================================================
 * Define las operaciones relacionadas con las
 * especialidades del Sistema Hospitalario.
 *
 * Se utiliza en:
 * - Administración de usuarios.
 * - CU-03: Agendamiento de citas.
 *
 * CU-14: Mantenimiento de Catálogos del Sistema.
 * =========================================================
 */
public interface EspecialidadService {

    /**
     * Obtiene todas las especialidades registradas,
     * incluyendo activas e inactivas.
     *
     * @return lista completa de especialidades
     */
    List<Especialidad> listarTodas();

    /**
     * Obtiene únicamente las especialidades activas,
     * ordenadas alfabéticamente.
     *
     * @return lista de especialidades activas
     */
    List<Especialidad> listarActivas();

    /**
     * Obtiene las especialidades disponibles en la
     * sucursal seleccionada.
     *
     * Una especialidad estará disponible cuando exista
     * al menos un médico activo con esa especialidad
     * dentro de la sucursal indicada.
     *
     * @param idSucursal identificador de la sucursal
     * @return especialidades disponibles
     */
    List<Especialidad> listarDisponiblesPorSucursal(
            Long idSucursal
    );

    /**
     * Busca una especialidad mediante su identificador.
     *
     * @param idEspecialidad identificador de especialidad
     * @return especialidad encontrada, si existe
     */
    Optional<Especialidad> buscarPorId(
            Long idEspecialidad
    );

    /**
     * Guarda una especialidad nueva o actualiza
     * una especialidad existente.
     *
     * @param especialidad especialidad que se guardará
     * @return especialidad guardada
     */
    Especialidad guardar(
            Especialidad especialidad
    );


    // =====================================================
    // CU-14 - LISTADO ADMINISTRATIVO
    // =====================================================

    /**
     * Lista especialidades con paginación.
     *
     * Permite filtrar por nombre y estado.
     *
     * nombre = null: sin filtro por nombre.
     * estado = null: activas e inactivas.
     */
    Page<Especialidad> buscarParaMantenimiento(
            String nombre,
            Boolean estado,
            Pageable pageable
    );


    // =====================================================
    // CU-14 - CREAR ESPECIALIDAD
    // =====================================================

    /**
     * Crea una nueva especialidad.
     *
     * Debe validar:
     * - Administrador autorizado.
     * - Nombre obligatorio y sin duplicados.
     * - Descripción obligatoria.
     * - Registro de auditoría.
     */
    Especialidad crearParaMantenimiento(
            String nombre,
            String descripcion,
            Long idAdministrador
    );


    // =====================================================
    // CU-14 - ACTUALIZAR ESPECIALIDAD
    // =====================================================

    /**
     * Actualiza una especialidad existente.
     *
     * Conserva el identificador y las relaciones
     * con médicos, sucursales y citas.
     */
    Especialidad actualizarParaMantenimiento(
            Long idEspecialidad,
            String nombre,
            String descripcion,
            Long idAdministrador
    );


    // =====================================================
    // CU-14 - DESACTIVAR ESPECIALIDAD
    // =====================================================

    /**
     * Realiza una desactivación lógica.
     *
     * No elimina el registro de PostgreSQL.
     */
    void desactivarParaMantenimiento(
            Long idEspecialidad,
            Long idAdministrador
    );


    // =====================================================
    // CU-14 - REACTIVAR ESPECIALIDAD
    // =====================================================

    /**
     * Reactiva una especialidad existente.
     *
     * No modifica las citas históricas.
     */
    void reactivarParaMantenimiento(
            Long idEspecialidad,
            Long idAdministrador
    );
}
