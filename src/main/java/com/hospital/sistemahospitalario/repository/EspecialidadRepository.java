
package com.hospital.sistemahospitalario.repository;

import com.hospital.sistemahospitalario.model.Especialidad;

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
 * REPOSITORY: Especialidad
 * =========================================================
 * Permite realizar operaciones CRUD y consultas sobre la
 * tabla "especialidades" utilizando Spring Data JPA.
 *
 * En el CU-03 se utiliza para mostrar las especialidades
 * disponibles según la sucursal seleccionada.
 *
 * A partir del CU-13 también se valida que la combinación
 * sucursal + especialidad se encuentre habilitada.
 *
 * =========================================================
 * CU-14 - MANTENIMIENTO DE CATÁLOGOS
 * =========================================================
 *
 * Se agregan consultas administrativas para:
 *
 * - Buscar especialidades por nombre.
 * - Verificar nombres duplicados.
 * - Listar registros con paginación y filtros.
 *
 * Se conservan todas las consultas anteriores.
 *
 * =========================================================
 */
@Repository
public interface EspecialidadRepository
        extends JpaRepository<Especialidad, Long> {

    /**
     * Obtiene todas las especialidades activas ordenadas
     * alfabéticamente.
     *
     * @return lista de especialidades activas
     */
    List<Especialidad>
    findByEstadoTrueOrderByNombreEspecialidadAsc();


    /**
     * =====================================================
     * CU-03 / CU-13
     * ESPECIALIDADES DISPONIBLES POR SUCURSAL
     * =====================================================
     *
     * Una especialidad se considera disponible cuando:
     *
     * - La sucursal seleccionada está activa.
     * - La especialidad está activa.
     * - Existe una relación SucursalEspecialidad activa.
     * - Existe al menos un médico activo.
     * - El médico pertenece a la sucursal seleccionada.
     * - El médico pertenece a la especialidad.
     * - El usuario tiene el rol indicado.
     *
     * DISTINCT evita mostrar una especialidad repetida
     * cuando varios médicos poseen la misma especialidad.
     *
     * @param idSucursal identificador de la sucursal
     * @param nombreRol nombre del rol Médico
     * @return especialidades disponibles en la sucursal
     */
    @Query("""
            SELECT DISTINCT u.especialidad
            FROM Usuario u
            WHERE u.sucursal.idSucursal = :idSucursal
              AND u.sucursal.estado = true
              AND u.especialidad IS NOT NULL
              AND u.estado = true
              AND u.especialidad.estado = true
              AND LOWER(u.rol.nombreRol) = LOWER(:nombreRol)

              AND EXISTS (
                    SELECT se.idSucursalEspecialidad
                    FROM SucursalEspecialidad se
                    WHERE se.sucursal.idSucursal = :idSucursal
                      AND se.especialidad.idEspecialidad =
                          u.especialidad.idEspecialidad
                      AND se.estado = true
              )

            ORDER BY u.especialidad.nombreEspecialidad ASC
            """)
    List<Especialidad> buscarDisponiblesPorSucursal(
            @Param("idSucursal") Long idSucursal,
            @Param("nombreRol") String nombreRol
    );


    // =====================================================
    // CU-14 - BUSCAR POR NOMBRE
    // =====================================================

    /**
     * Permite localizar una especialidad por nombre,
     * sin importar mayúsculas o minúsculas.
     */
    Optional<Especialidad> findByNombreEspecialidadIgnoreCase(
            String nombreEspecialidad
    );


    // =====================================================
    // CU-14 - VALIDAR NOMBRE DUPLICADO
    // =====================================================

    /**
     * Verifica si existe una especialidad con ese nombre.
     */
    boolean existsByNombreEspecialidadIgnoreCase(
            String nombreEspecialidad
    );


    // =====================================================
    // CU-14 - VALIDAR DUPLICADO AL EDITAR
    // =====================================================

    /**
     * Comprueba si otro registro utiliza el mismo nombre.
     * Excluye la especialidad que estamos modificando.
     */
    boolean existsByNombreEspecialidadIgnoreCaseAndIdEspecialidadNot(
            String nombreEspecialidad,
            Long idEspecialidad
    );


    // =====================================================
    // CU-14 - LISTADO ADMINISTRATIVO CON FILTROS
    // =====================================================

    /**
     * Permite:
     *
     * - Buscar por nombre.
     * - Filtrar por estado.
     * - Mostrar todas las especialidades.
     * - Utilizar paginación.
     *
     * Si nombre es NULL, no aplica filtro de nombre.
     * Si estado es NULL, muestra activas e inactivas.
     */

    // =====================================================
    // CU-14 - LISTADO ADMINISTRATIVO CON FILTROS
    // =====================================================

    /**
     * Permite:
     *
     * - Buscar por nombre.
     * - Filtrar por estado.
     * - Mostrar todas las especialidades.
     * - Utilizar paginación.
     *
     * Se utiliza CAST para indicar a PostgreSQL
     * que el parámetro de búsqueda es texto y evitar
     * el error lower(bytea) cuando llega NULL.
     */
    @Query("""
           SELECT e
           FROM Especialidad e
           WHERE (
               :nombre IS NULL
               OR LOWER(e.nombreEspecialidad)
                  LIKE LOWER(CONCAT('%', CAST(:nombre AS string), '%'))
           )
           AND (
               :estado IS NULL
               OR e.estado = :estado
           )
           """)
    Page<Especialidad> buscarParaMantenimiento(
            @Param("nombre") String nombre,
            @Param("estado") Boolean estado,
            Pageable pageable
    );
    }

