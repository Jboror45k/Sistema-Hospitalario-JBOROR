package com.hospital.sistemahospitalario.repository;

import com.hospital.sistemahospitalario.model.Usuario;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import org.springframework.data.repository.query.Param;

import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * =========================================================
 * REPOSITORY: Usuario
 * =========================================================
 * Permite realizar operaciones CRUD y consultas
 * personalizadas sobre la tabla "usuarios".
 *
 * Se utiliza en:
 * - CU-01: Mantenimiento de usuarios.
 * - CU-02: Registro de usuarios externos.
 * - CU-03: Agendamiento de citas.
 * - CU-00: Inicio de sesión del paciente.
 * - CU-08: Validación del médico autenticado.
 * - CU-13: Configuración de Sedes y Especialidades.
 * =========================================================
 */
@Repository
public interface UsuarioRepository
        extends JpaRepository<Usuario, Long> {

    // =====================================================
    // VALIDACIONES DE DUPLICADOS
    // =====================================================

    /**
     * Verifica si existe un nombre de usuario.
     */
    boolean existsByNombreUsuario(
            String nombreUsuario
    );

    /**
     * Verifica si existe un correo electrónico.
     */
    boolean existsByCorreoElectronico(
            String correoElectronico
    );

    /**
     * Verifica si existe un DPI registrado.
     */
    boolean existsByDpi(
            String dpi
    );


    // =====================================================
    // BÚSQUEDAS INDIVIDUALES
    // =====================================================

    /**
     * Busca un usuario por su nombre de usuario,
     * sin diferenciar mayúsculas y minúsculas.
     *
     * Se utiliza para validar el inicio de sesión.
     */
    Optional<Usuario> findByNombreUsuarioIgnoreCase(
            String nombreUsuario
    );

    /**
     * Busca una cuenta mediante el DPI.
     *
     * Se utiliza en el portal para comprobar si
     * el paciente ya está registrado.
     */
    Optional<Usuario> findByDpi(
            String dpi
    );


    // =====================================================
    // CU-01
    // BÚSQUEDA GENERAL EXISTENTE
    // =====================================================

    /**
     * Conserva la búsqueda general que ya existía.
     *
     * Busca por:
     * - Nombre.
     * - Usuario.
     * - Correo electrónico.
     * - DPI.
     *
     * Se mantiene por compatibilidad con otras partes
     * del proyecto que todavía puedan utilizarla.
     */
    @Query("""
            SELECT u
            FROM Usuario u
            WHERE LOWER(u.nombreCompleto)
                      LIKE LOWER(CONCAT('%', :busqueda, '%'))
               OR LOWER(u.nombreUsuario)
                      LIKE LOWER(CONCAT('%', :busqueda, '%'))
               OR LOWER(u.correoElectronico)
                      LIKE LOWER(CONCAT('%', :busqueda, '%'))
               OR u.dpi
                      LIKE CONCAT('%', :busqueda, '%')
            """)
    Page<Usuario> buscarUsuarios(
            @Param("busqueda") String busqueda,
            Pageable pageable
    );


    // =====================================================
    // CU-01
    // RN-CU01-01 - FILTRAR POR CAMPO
    // =====================================================

    /**
     * Filtro por identificador.
     *
     * La búsqueda por ID es exacta.
     */
    @Query("""
            SELECT u
            FROM Usuario u
            WHERE u.idUsuario = :idUsuario
            """)
    Page<Usuario> buscarPorIdUsuario(
            @Param("idUsuario") Long idUsuario,
            Pageable pageable
    );

    /**
     * Filtro por nombre completo.
     */
    @Query("""
            SELECT u
            FROM Usuario u
            WHERE LOWER(u.nombreCompleto)
                  LIKE LOWER(CONCAT('%', :criterio, '%'))
            """)
    Page<Usuario> buscarPorNombre(
            @Param("criterio") String criterio,
            Pageable pageable
    );

    /**
     * Filtro por nombre de usuario.
     */
    @Query("""
            SELECT u
            FROM Usuario u
            WHERE LOWER(u.nombreUsuario)
                  LIKE LOWER(CONCAT('%', :criterio, '%'))
            """)
    Page<Usuario> buscarPorNombreUsuario(
            @Param("criterio") String criterio,
            Pageable pageable
    );

    /**
     * Filtro por correo electrónico.
     */
    @Query("""
            SELECT u
            FROM Usuario u
            WHERE LOWER(u.correoElectronico)
                  LIKE LOWER(CONCAT('%', :criterio, '%'))
            """)
    Page<Usuario> buscarPorCorreoElectronico(
            @Param("criterio") String criterio,
            Pageable pageable
    );

    /**
     * Filtro por DPI.
     */
    @Query("""
            SELECT u
            FROM Usuario u
            WHERE u.dpi
                  LIKE CONCAT('%', :criterio, '%')
            """)
    Page<Usuario> buscarPorDpi(
            @Param("criterio") String criterio,
            Pageable pageable
    );

    /**
     * Filtro por NIT.
     */
    @Query("""
            SELECT u
            FROM Usuario u
            WHERE LOWER(u.nit)
                  LIKE LOWER(CONCAT('%', :criterio, '%'))
            """)
    Page<Usuario> buscarPorNit(
            @Param("criterio") String criterio,
            Pageable pageable
    );

    /**
     * Filtro por rol.
     */
    @Query("""
            SELECT u
            FROM Usuario u
            WHERE u.rol IS NOT NULL
              AND LOWER(u.rol.nombreRol)
                  LIKE LOWER(CONCAT('%', :criterio, '%'))
            """)
    Page<Usuario> buscarPorRol(
            @Param("criterio") String criterio,
            Pageable pageable
    );

    /**
     * Filtro por sucursal.
     */
    @Query("""
            SELECT u
            FROM Usuario u
            WHERE u.sucursal IS NOT NULL
              AND LOWER(u.sucursal.nombreSucursal)
                  LIKE LOWER(CONCAT('%', :criterio, '%'))
            """)
    Page<Usuario> buscarPorSucursal(
            @Param("criterio") String criterio,
            Pageable pageable
    );


    // =====================================================
    // CU-03 / CU-13
    // MÉDICOS POR SUCURSAL Y ESPECIALIDAD
    // =====================================================

    /**
     * Obtiene los médicos activos de una sucursal
     * y especialidad determinadas.
     *
     * A partir del CU-13 también exige que la combinación
     * sucursal + especialidad se encuentre habilitada.
     *
     * Un médico solamente se considera disponible cuando:
     *
     * - El usuario está activo.
     * - La sucursal está activa.
     * - La especialidad está activa.
     * - El médico pertenece a la sucursal indicada.
     * - El médico pertenece a la especialidad indicada.
     * - Tiene el rol Médico.
     * - Existe una relación SucursalEspecialidad activa
     *   para la combinación seleccionada.
     */
    @Query("""
            SELECT u
            FROM Usuario u
            WHERE u.estado = true

              AND u.sucursal.idSucursal = :idSucursal
              AND u.sucursal.estado = true

              AND u.especialidad IS NOT NULL
              AND u.especialidad.idEspecialidad = :idEspecialidad
              AND u.especialidad.estado = true

              AND LOWER(u.rol.nombreRol) = LOWER(:nombreRol)

              AND EXISTS (
                    SELECT se.idSucursalEspecialidad
                    FROM SucursalEspecialidad se
                    WHERE se.sucursal.idSucursal = :idSucursal
                      AND se.especialidad.idEspecialidad = :idEspecialidad
                      AND se.estado = true
              )

            ORDER BY u.nombreCompleto ASC
            """)
    List<Usuario> buscarMedicosPorSucursalYEspecialidad(
            @Param("idSucursal") Long idSucursal,
            @Param("idEspecialidad") Long idEspecialidad,
            @Param("nombreRol") String nombreRol
    );


    // =====================================================
    // CU-08
    // BUSCAR MÉDICO / USUARIO INTERNO CON DATOS DE SEGURIDAD
    // =====================================================
    //
    // Carga en una misma consulta:
    //
    // - rol
    // - sucursal
    // - especialidad
    //
    // Se utiliza para validar al médico autenticado
    // directamente contra la base de datos y no confiar
    // únicamente en los datos almacenados en sesión.
    // =====================================================

    @EntityGraph(
            attributePaths = {
                    "rol",
                    "sucursal",
                    "especialidad"
            }
    )
    Optional<Usuario> findByIdUsuario(
            Long idUsuario
    );
}