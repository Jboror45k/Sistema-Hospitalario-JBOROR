
package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.model.Rol;
import com.hospital.sistemahospitalario.repository.RolRepository;

import jakarta.persistence.EntityManager;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * =========================================================
 * IMPLEMENTACIÓN DEL SERVICIO: Rol
 * =========================================================
 * Conecta la lógica de roles con RolRepository.
 *
 * CU-14:
 * Mantenimiento del catálogo de roles.
 *
 * Protege los roles principales utilizados por
 * la autenticación, los usuarios y los interceptores.
 *
 * =========================================================
 */
@Service
public class RolServiceImpl implements RolService {

    private final RolRepository rolRepository;

    private final EntityManager entityManager;

    // =====================================================
    // ROLES PROTEGIDOS DEL SISTEMA
    // =====================================================

    private static final Set<Long> IDS_PROTEGIDOS =
            Set.of(1L, 2L, 3L, 4L, 5L, 6L, 7L, 8L);

    private static final Set<String> NOMBRES_PROTEGIDOS =
            Set.of(
                    "administrador",
                    "médico",
                    "enfermero",
                    "recepcionista",
                    "cajero",
                    "laboratorista",
                    "farmacéutico",
                    "paciente"
            );

    /**
     * Spring Boot inyecta automáticamente el repositorio
     * y el administrador de entidades de JPA.
     */
    public RolServiceImpl(
            RolRepository rolRepository,
            EntityManager entityManager
    ) {
        this.rolRepository = rolRepository;
        this.entityManager = entityManager;
    }

    /**
     * Devuelve todos los roles almacenados.
     *
     * Se conserva su comportamiento original para
     * mantener compatibilidad con el CU-01.
     */
    @Override
    @Transactional(readOnly = true)
    public List<Rol> listarTodos() {
        return rolRepository.findAll();
    }

    /**
     * Busca un rol por su identificador.
     */
    @Override
    @Transactional(readOnly = true)
    public Optional<Rol> buscarPorId(Long idRol) {

        if (idRol == null) {
            return Optional.empty();
        }

        return rolRepository.findById(idRol);
    }

    /**
     * Guarda o actualiza un rol.
     *
     * Conserva el método original y agrega
     * las validaciones del CU-14.
     */
    @Override
    @Transactional
    public Rol guardar(Rol rol) {

        if (rol == null) {
            throw new IllegalArgumentException(
                    "Los datos del rol son obligatorios."
            );
        }

        String nombre = limpiarNombre(
                rol.getNombreRol()
        );

        String descripcion = limpiarDescripcion(
                rol.getDescripcion()
        );

        // =================================================
        // CREACIÓN
        // =================================================

        if (rol.getIdRol() == null) {

            if (esNombreProtegido(nombre)) {
                throw new IllegalArgumentException(
                        "Este nombre corresponde a un rol "
                                + "reservado del sistema."
                );
            }

            validarNombreDuplicado(nombre, null);

            Rol nuevo = new Rol(nombre);

            nuevo.setDescripcion(descripcion);
            nuevo.setActivo(true);

            return rolRepository.save(nuevo);
        }

        // =================================================
        // EDICIÓN
        // =================================================

        Rol existente = rolRepository
                .findById(rol.getIdRol())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "El rol solicitado no existe."
                        )
                );

        // =================================================
        // PROTEGER ROLES ORIGINALES
        // =================================================

        if (esRolProtegido(existente)) {

            if (!existente.getNombreRol()
                    .equals(nombre)) {

                throw new IllegalStateException(
                        "No se puede modificar el nombre "
                                + "de un rol esencial del sistema."
                );
            }

            if (Boolean.FALSE.equals(rol.getActivo())) {
                throw new IllegalStateException(
                        "No se puede desactivar "
                                + "un rol esencial del sistema."
                );
            }

            existente.setDescripcion(descripcion);

            return rolRepository.save(existente);
        }

        // =================================================
        // VALIDAR CAMBIO DE NOMBRE
        // =================================================

        if (!existente.getNombreRol()
                .equals(nombre)) {

            if (esNombreProtegido(nombre)) {
                throw new IllegalArgumentException(
                        "Este nombre está reservado "
                                + "para un rol del sistema."
                );
            }

            if (tieneUsuariosAsignados(
                    existente.getIdRol()
            )) {
                throw new IllegalStateException(
                        "No se puede cambiar el nombre "
                                + "de un rol asignado a usuarios."
                );
            }
        }

        validarNombreDuplicado(
                nombre,
                existente.getIdRol()
        );

        // =================================================
        // ACTUALIZAR
        // =================================================

        existente.setNombreRol(nombre);
        existente.setDescripcion(descripcion);

        // El estado se cambia únicamente mediante
        // las operaciones de activar y desactivar.

        return rolRepository.save(existente);
    }

    // =====================================================
    // CU-14 - LISTAR CON PAGINACIÓN
    // =====================================================

    @Override
    @Transactional(readOnly = true)
    public Page<Rol> listarPaginado(
            Pageable pageable
    ) {
        return rolRepository.findAll(pageable);
    }

    // =====================================================
    // CU-14 - BUSCAR POR NOMBRE
    // =====================================================

    @Override
    @Transactional(readOnly = true)
    public Page<Rol> buscarPorNombre(
            String nombre,
            Pageable pageable
    ) {

        if (nombre == null || nombre.isBlank()) {
            return listarPaginado(pageable);
        }

        return rolRepository
                .findByNombreRolContainingIgnoreCase(
                        nombre.trim(),
                        pageable
                );
    }

    // =====================================================
    // CU-14 - LISTAR ROLES ACTIVOS
    // =====================================================

    @Override
    @Transactional(readOnly = true)
    public List<Rol> listarActivos() {

        return rolRepository
                .findByActivoTrueOrderByNombreRolAsc();
    }

    // =====================================================
    // CU-14 - DESACTIVACIÓN LÓGICA
    // =====================================================

    @Override
    @Transactional
    public void desactivar(Long idRol) {

        Rol rol = obtenerRolObligatorio(idRol);

        if (esRolProtegido(rol)) {
            throw new IllegalStateException(
                    "No se puede desactivar un rol "
                            + "esencial del hospital."
            );
        }

        if (tieneUsuariosAsignados(idRol)) {
            throw new IllegalStateException(
                    "No se puede desactivar este rol "
                            + "porque tiene usuarios asignados."
            );
        }

        if (Boolean.FALSE.equals(rol.getActivo())) {
            throw new IllegalStateException(
                    "El rol ya se encuentra inactivo."
            );
        }

        rol.setActivo(false);

        rolRepository.save(rol);
    }

    // =====================================================
    // CU-14 - REACTIVACIÓN
    // =====================================================

    @Override
    @Transactional
    public void reactivar(Long idRol) {

        Rol rol = obtenerRolObligatorio(idRol);

        if (esRolProtegido(rol)) {
            throw new IllegalStateException(
                    "Los roles esenciales deben "
                            + "permanecer activos."
            );
        }

        if (Boolean.TRUE.equals(rol.getActivo())) {
            throw new IllegalStateException(
                    "El rol ya se encuentra activo."
            );
        }

        rol.setActivo(true);

        rolRepository.save(rol);
    }

    // =====================================================
    // VALIDACIONES INTERNAS
    // =====================================================

    private Rol obtenerRolObligatorio(Long idRol) {

        if (idRol == null || idRol <= 0) {
            throw new IllegalArgumentException(
                    "El identificador del rol no es válido."
            );
        }

        return rolRepository.findById(idRol)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "El rol solicitado no existe."
                        )
                );
    }

    private String limpiarNombre(String nombre) {

        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException(
                    "El nombre es obligatorio."
            );
        }

        String limpio = nombre.trim()
                .replaceAll("\\s+", " ");

        if (limpio.length() > 200) {
            throw new IllegalArgumentException(
                    "El nombre no puede exceder "
                            + "los 200 caracteres."
            );
        }

        return limpio;
    }

    private String limpiarDescripcion(
            String descripcion
    ) {

        if (descripcion == null
                || descripcion.isBlank()) {
            return null;
        }

        String limpio = descripcion.trim();

        if (limpio.length() > 500) {
            throw new IllegalArgumentException(
                    "La descripción no puede exceder "
                            + "los 500 caracteres."
            );
        }

        return limpio;
    }

    private void validarNombreDuplicado(
            String nombre,
            Long idActual
    ) {

        boolean duplicado;

        if (idActual == null) {

            duplicado = rolRepository
                    .existsByNombreRolIgnoreCase(nombre);

        } else {

            duplicado = rolRepository
                    .existsByNombreRolIgnoreCaseAndIdRolNot(
                            nombre,
                            idActual
                    );
        }

        if (duplicado) {
            throw new IllegalArgumentException(
                    "Ya existe un registro con el nombre "
                            + nombre + "."
            );
        }
    }

    private boolean esRolProtegido(Rol rol) {

        return rol != null
                && (
                IDS_PROTEGIDOS.contains(rol.getIdRol())
                        || esNombreProtegido(
                        rol.getNombreRol()
                )
        );
    }

    private boolean esNombreProtegido(
            String nombre
    ) {

        return nombre != null
                && NOMBRES_PROTEGIDOS.contains(
                nombre.trim()
                        .toLowerCase(
                                java.util.Locale.ROOT
                        )
        );
    }

    /**
     * Comprueba en PostgreSQL si existen usuarios
     * vinculados al rol.
     *
     * No modifica UsuarioRepository ni Usuario.java.
     */
    private boolean tieneUsuariosAsignados(
            Long idRol
    ) {

        Long cantidad = entityManager
                .createQuery(
                        """
                        SELECT COUNT(u)
                        FROM Usuario u
                        WHERE u.rol.idRol = :idRol
                        """,
                        Long.class
                )
                .setParameter("idRol", idRol)
                .getSingleResult();

        return cantidad > 0;
    }
}
