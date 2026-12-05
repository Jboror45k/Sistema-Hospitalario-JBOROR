package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.model.Especialidad;
import com.hospital.sistemahospitalario.model.Sucursal;
import com.hospital.sistemahospitalario.model.SucursalEspecialidad;
import com.hospital.sistemahospitalario.model.Usuario;

import com.hospital.sistemahospitalario.repository.EspecialidadRepository;
import com.hospital.sistemahospitalario.repository.SucursalEspecialidadRepository;
import com.hospital.sistemahospitalario.repository.SucursalRepository;
import com.hospital.sistemahospitalario.repository.UsuarioRepository;

import org.springframework.dao.DataIntegrityViolationException;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * =========================================================
 * IMPLEMENTACIÓN DEL SERVICIO:
 * SucursalEspecialidad
 * =========================================================
 *
 * CU-13 - Configuración de Sedes y Especialidades.
 *
 * Contiene la lógica necesaria para:
 *
 * - Listar asignaciones.
 * - Filtrar por ID.
 * - Crear relaciones entre sucursal y especialidad.
 * - Evitar combinaciones duplicadas.
 * - Reactivar asignaciones anteriores.
 * - Desactivar mediante borrado lógico.
 * - Validar que las operaciones sean realizadas
 *   por un Administrador activo.
 * - Registrar auditoría.
 * - Verificar si una combinación continúa activa.
 *
 * =========================================================
 */
@Service
public class SucursalEspecialidadServiceImpl
        implements SucursalEspecialidadService {

    private static final String ROL_ADMINISTRADOR =
            "Administrador";

    private static final String MODULO_AUDITORIA =
            "CONFIGURACION_SEDES_ESPECIALIDADES";

    private static final String ENTIDAD_AUDITORIA =
            "SUCURSAL_ESPECIALIDAD";


    private final SucursalEspecialidadRepository
            sucursalEspecialidadRepository;

    private final SucursalRepository
            sucursalRepository;

    private final EspecialidadRepository
            especialidadRepository;

    private final UsuarioRepository
            usuarioRepository;

    private final AuditoriaService
            auditoriaService;


    /**
     * =====================================================
     * CONSTRUCTOR
     * =====================================================
     */
    public SucursalEspecialidadServiceImpl(
            SucursalEspecialidadRepository
                    sucursalEspecialidadRepository,
            SucursalRepository sucursalRepository,
            EspecialidadRepository especialidadRepository,
            UsuarioRepository usuarioRepository,
            AuditoriaService auditoriaService
    ) {

        this.sucursalEspecialidadRepository =
                sucursalEspecialidadRepository;

        this.sucursalRepository =
                sucursalRepository;

        this.especialidadRepository =
                especialidadRepository;

        this.usuarioRepository =
                usuarioRepository;

        this.auditoriaService =
                auditoriaService;
    }


    /**
     * =====================================================
     * LISTAR
     * =====================================================
     */
    @Override
    @Transactional(readOnly = true)
    public Page<SucursalEspecialidad> listar(
            Pageable pageable
    ) {

        if (pageable == null) {

            throw new IllegalArgumentException(
                    "La configuración de paginación es obligatoria."
            );
        }

        return sucursalEspecialidadRepository
                .findAll(pageable);
    }


    /**
     * =====================================================
     * FILTRAR POR ID
     * =====================================================
     */
    @Override
    @Transactional(readOnly = true)
    public Page<SucursalEspecialidad> buscarPorId(
            Long idSucursalEspecialidad,
            Pageable pageable
    ) {

        if (pageable == null) {

            throw new IllegalArgumentException(
                    "La configuración de paginación es obligatoria."
            );
        }

        if (idSucursalEspecialidad == null
                || idSucursalEspecialidad <= 0) {

            return Page.empty(pageable);
        }

        return sucursalEspecialidadRepository
                .findByIdSucursalEspecialidad(
                        idSucursalEspecialidad,
                        pageable
                );
    }


    /**
     * =====================================================
     * BUSCAR POR ID
     * =====================================================
     */
    @Override
    @Transactional(readOnly = true)
    public Optional<SucursalEspecialidad> buscarPorId(
            Long idSucursalEspecialidad
    ) {

        if (idSucursalEspecialidad == null
                || idSucursalEspecialidad <= 0) {

            return Optional.empty();
        }

        return sucursalEspecialidadRepository
                .findByIdSucursalEspecialidad(
                        idSucursalEspecialidad
                );
    }


    /**
     * =====================================================
     * ASIGNAR ESPECIALIDAD A SUCURSAL
     * =====================================================
     */
    @Override
    @Transactional
    public SucursalEspecialidad asignar(
            Long idSucursal,
            Long idEspecialidad,
            Long idAdministrador
    ) {

        Usuario administrador =
                validarAdministrador(
                        idAdministrador
                );

        Sucursal sucursal =
                validarSucursalActiva(
                        idSucursal
                );

        Especialidad especialidad =
                validarEspecialidadActiva(
                        idEspecialidad
                );


        Optional<SucursalEspecialidad>
                asignacionExistente =
                sucursalEspecialidadRepository
                        .findBySucursalIdSucursalAndEspecialidadIdEspecialidad(
                                idSucursal,
                                idEspecialidad
                        );


        /**
         * =================================================
         * ASIGNACIÓN YA EXISTENTE
         * =================================================
         */
        if (asignacionExistente.isPresent()) {

            SucursalEspecialidad relacion =
                    asignacionExistente.get();


            /**
             * Ya existe activa.
             */
            if (relacion.estaActiva()) {

                throw new IllegalStateException(
                        "Esta combinación de sede y especialidad "
                                + "ya existe en el sistema."
                );
            }


            /**
             * Existe, pero estaba inactiva.
             *
             * Se reactiva en lugar de crear otra fila
             * porque la base de datos mantiene una restricción
             * UNIQUE para sucursal + especialidad.
             */
            relacion.activar();

            SucursalEspecialidad relacionReactivada =
                    sucursalEspecialidadRepository
                            .saveAndFlush(
                                    relacion
                            );


            registrarAuditoria(
                    administrador,
                    relacionReactivada,
                    "REACTIVAR_ASIGNACION",
                    "Se reactivó la especialidad "
                            + especialidad.getNombreEspecialidad()
                            + " en la sucursal "
                            + sucursal.getNombreSucursal()
                            + "."
            );


            return relacionReactivada;
        }


        /**
         * =================================================
         * CREAR NUEVA ASIGNACIÓN
         * =================================================
         */
        SucursalEspecialidad nuevaRelacion =
                new SucursalEspecialidad(
                        sucursal,
                        especialidad
                );


        try {

            SucursalEspecialidad relacionGuardada =
                    sucursalEspecialidadRepository
                            .saveAndFlush(
                                    nuevaRelacion
                            );


            registrarAuditoria(
                    administrador,
                    relacionGuardada,
                    "ASIGNAR_ESPECIALIDAD",
                    "Se asignó la especialidad "
                            + especialidad.getNombreEspecialidad()
                            + " a la sucursal "
                            + sucursal.getNombreSucursal()
                            + "."
            );


            return relacionGuardada;

        } catch (DataIntegrityViolationException ex) {

            /**
             * Protección adicional ante condiciones de carrera.
             *
             * Aunque dos solicitudes intentaran crear la misma
             * combinación al mismo tiempo, la restricción UNIQUE
             * de PostgreSQL impedirá el duplicado.
             */
            throw new IllegalStateException(
                    "Esta combinación de sede y especialidad "
                            + "ya existe en el sistema."
            );
        }
    }


    /**
     * =====================================================
     * DESACTIVAR
     * =====================================================
     */
    @Override
    @Transactional
    public void desactivar(
            Long idSucursalEspecialidad,
            Long idAdministrador
    ) {

        Usuario administrador =
                validarAdministrador(
                        idAdministrador
                );


        SucursalEspecialidad relacion =
                obtenerRelacion(
                        idSucursalEspecialidad
                );


        if (!relacion.estaActiva()) {

            throw new IllegalStateException(
                    "La asignación ya se encuentra inactiva."
            );
        }


        relacion.desactivar();


        SucursalEspecialidad relacionGuardada =
                sucursalEspecialidadRepository
                        .saveAndFlush(
                                relacion
                        );


        registrarAuditoria(
                administrador,
                relacionGuardada,
                "DESACTIVAR_ASIGNACION",
                "Se desactivó la especialidad "
                        + relacionGuardada
                        .getEspecialidad()
                        .getNombreEspecialidad()
                        + " en la sucursal "
                        + relacionGuardada
                        .getSucursal()
                        .getNombreSucursal()
                        + "."
        );
    }


    /**
     * =====================================================
     * REACTIVAR
     * =====================================================
     */
    @Override
    @Transactional
    public void reactivar(
            Long idSucursalEspecialidad,
            Long idAdministrador
    ) {

        Usuario administrador =
                validarAdministrador(
                        idAdministrador
                );


        SucursalEspecialidad relacion =
                obtenerRelacion(
                        idSucursalEspecialidad
                );


        if (relacion.estaActiva()) {

            throw new IllegalStateException(
                    "La asignación ya se encuentra activa."
            );
        }


        /**
         * No permitimos reactivar la relación si alguno
         * de los catálogos fue desactivado posteriormente.
         */
        validarSucursalActiva(
                relacion.getSucursal()
                        .getIdSucursal()
        );

        validarEspecialidadActiva(
                relacion.getEspecialidad()
                        .getIdEspecialidad()
        );


        relacion.activar();


        SucursalEspecialidad relacionGuardada =
                sucursalEspecialidadRepository
                        .saveAndFlush(
                                relacion
                        );


        registrarAuditoria(
                administrador,
                relacionGuardada,
                "REACTIVAR_ASIGNACION",
                "Se reactivó la especialidad "
                        + relacionGuardada
                        .getEspecialidad()
                        .getNombreEspecialidad()
                        + " en la sucursal "
                        + relacionGuardada
                        .getSucursal()
                        .getNombreSucursal()
                        + "."
        );
    }


    /**
     * =====================================================
     * VALIDAR SI LA RELACIÓN ESTÁ ACTIVA
     * =====================================================
     */
    @Override
    @Transactional(readOnly = true)
    public boolean estaActiva(
            Long idSucursal,
            Long idEspecialidad
    ) {

        if (idSucursal == null
                || idSucursal <= 0
                || idEspecialidad == null
                || idEspecialidad <= 0) {

            return false;
        }


        return sucursalEspecialidadRepository
                .existsBySucursalIdSucursalAndEspecialidadIdEspecialidadAndEstadoTrue(
                        idSucursal,
                        idEspecialidad
                );
    }


    /**
     * =====================================================
     * OBTENER RELACIÓN
     * =====================================================
     */
    private SucursalEspecialidad obtenerRelacion(
            Long idSucursalEspecialidad
    ) {

        if (idSucursalEspecialidad == null
                || idSucursalEspecialidad <= 0) {

            throw new IllegalArgumentException(
                    "La asignación seleccionada no es válida."
            );
        }


        return sucursalEspecialidadRepository
                .findByIdSucursalEspecialidad(
                        idSucursalEspecialidad
                )
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "La asignación seleccionada no existe."
                        )
                );
    }


    /**
     * =====================================================
     * VALIDAR SUCURSAL
     * =====================================================
     */
    private Sucursal validarSucursalActiva(
            Long idSucursal
    ) {

        if (idSucursal == null
                || idSucursal <= 0) {

            throw new IllegalArgumentException(
                    "Debe seleccionar una sede."
            );
        }


        Sucursal sucursal =
                sucursalRepository
                        .findById(
                                idSucursal
                        )
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "La sede seleccionada no existe."
                                )
                        );


        if (!Boolean.TRUE.equals(
                sucursal.getEstado()
        )) {

            throw new IllegalStateException(
                    "La sede seleccionada se encuentra inactiva."
            );
        }


        return sucursal;
    }


    /**
     * =====================================================
     * VALIDAR ESPECIALIDAD
     * =====================================================
     */
    private Especialidad validarEspecialidadActiva(
            Long idEspecialidad
    ) {

        if (idEspecialidad == null
                || idEspecialidad <= 0) {

            throw new IllegalArgumentException(
                    "Debe seleccionar una especialidad."
            );
        }


        Especialidad especialidad =
                especialidadRepository
                        .findById(
                                idEspecialidad
                        )
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "La especialidad seleccionada "
                                                + "no existe."
                                )
                        );


        if (!Boolean.TRUE.equals(
                especialidad.getEstado()
        )) {

            throw new IllegalStateException(
                    "La especialidad seleccionada "
                            + "se encuentra inactiva."
            );
        }


        return especialidad;
    }


    /**
     * =====================================================
     * VALIDAR ADMINISTRADOR
     * =====================================================
     *
     * No se confía únicamente en el rol almacenado
     * dentro de la sesión.
     *
     * El usuario se consulta nuevamente en PostgreSQL
     * antes de modificar la configuración.
     */
    private Usuario validarAdministrador(
            Long idAdministrador
    ) {

        if (idAdministrador == null
                || idAdministrador <= 0) {

            throw new IllegalStateException(
                    "No existe una sesión administrativa válida."
            );
        }


        Usuario administrador =
                usuarioRepository
                        .findByIdUsuario(
                                idAdministrador
                        )
                        .orElseThrow(() ->
                                new IllegalStateException(
                                        "El administrador autenticado "
                                                + "ya no existe."
                                )
                        );


        if (!Boolean.TRUE.equals(
                administrador.getEstado()
        )) {

            throw new IllegalStateException(
                    "La cuenta del administrador "
                            + "se encuentra inactiva."
            );
        }


        if (administrador.getRol() == null
                || administrador.getRol()
                .getNombreRol() == null
                || !administrador.getRol()
                .getNombreRol()
                .trim()
                .equalsIgnoreCase(
                        ROL_ADMINISTRADOR
                )) {

            throw new IllegalStateException(
                    "El usuario autenticado no tiene "
                            + "permisos de Administrador."
            );
        }


        /**
         * Todos los usuarios internos del sistema
         * deben tener una sucursal asignada.
         *
         * Además, la sucursal del Administrador se utiliza
         * para registrar correctamente la auditoría.
         */
        if (administrador.getSucursal() == null
                || administrador.getSucursal()
                .getIdSucursal() == null) {

            throw new IllegalStateException(
                    "El administrador no tiene una "
                            + "sucursal asignada."
            );
        }


        return administrador;
    }


    /**
     * =====================================================
     * REGISTRAR AUDITORÍA
     * =====================================================
     */
    private void registrarAuditoria(
            Usuario administrador,
            SucursalEspecialidad relacion,
            String accion,
            String descripcion
    ) {

        auditoriaService.registrar(
                administrador.getIdUsuario(),
                administrador.getNombreUsuario(),
                administrador.getRol()
                        .getNombreRol(),

                administrador.getSucursal()
                        .getIdSucursal(),

                administrador.getSucursal()
                        .getNombreSucursal(),

                MODULO_AUDITORIA,
                accion,
                ENTIDAD_AUDITORIA,

                relacion != null
                        ? relacion.getIdSucursalEspecialidad()
                        : null,

                descripcion
        );
    }
}