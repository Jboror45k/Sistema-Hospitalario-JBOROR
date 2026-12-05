
package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.model.Especialidad;
import com.hospital.sistemahospitalario.model.Usuario;

import com.hospital.sistemahospitalario.repository.EspecialidadRepository;
import com.hospital.sistemahospitalario.repository.UsuarioRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * =========================================================
 * IMPLEMENTACIÓN DEL SERVICIO: Especialidad
 * =========================================================
 * Contiene la lógica relacionada con las especialidades
 * del Sistema Hospitalario.
 *
 * Se utiliza en:
 * - Administración de usuarios.
 * - CU-03: Agendamiento de citas.
 *
 * CU-14:
 * - Mantenimiento de especialidades.
 * - Validación de duplicados.
 * - Activación y desactivación lógica.
 * - Auditoría de operaciones administrativas.
 * =========================================================
 */
@Service
public class EspecialidadServiceImpl
        implements EspecialidadService {

    /**
     * Nombre del rol utilizado para identificar
     * a los usuarios médicos.
     */
    private static final String ROL_MEDICO = "Médico";

    // =====================================================
    // CU-14 - ADMINISTRACIÓN
    // =====================================================

    private static final String ROL_ADMINISTRADOR = "Administrador";
    private static final String MODULO_AUDITORIA = "CATALOGOS";

    private final EspecialidadRepository especialidadRepository;

    private final UsuarioRepository usuarioRepository;

    private final AuditoriaService auditoriaService;

    /**
     * Spring Boot inyecta automáticamente el repositorio.
     *
     * CU-14 también requiere validar administradores
     * y registrar auditoría.
     */
    public EspecialidadServiceImpl(
            EspecialidadRepository especialidadRepository,
            UsuarioRepository usuarioRepository,
            AuditoriaService auditoriaService
    ) {
        this.especialidadRepository = especialidadRepository;
        this.usuarioRepository = usuarioRepository;
        this.auditoriaService = auditoriaService;
    }

    /**
     * Obtiene todas las especialidades registradas,
     * incluyendo activas e inactivas.
     */
    @Override
    @Transactional(readOnly = true)
    public List<Especialidad> listarTodas() {
        return especialidadRepository.findAll();
    }

    /**
     * Obtiene únicamente las especialidades activas,
     * ordenadas alfabéticamente.
     */
    @Override
    @Transactional(readOnly = true)
    public List<Especialidad> listarActivas() {

        return especialidadRepository
                .findByEstadoTrueOrderByNombreEspecialidadAsc();
    }

    /**
     * Obtiene las especialidades disponibles en una
     * sucursal determinada.
     *
     * Solo aparecerán especialidades que tengan al menos
     * un médico activo asignado a la sucursal.
     */
    @Override
    @Transactional(readOnly = true)
    public List<Especialidad> listarDisponiblesPorSucursal(
            Long idSucursal
    ) {

        if (idSucursal == null) {
            return List.of();
        }

        return especialidadRepository
                .buscarDisponiblesPorSucursal(
                        idSucursal,
                        ROL_MEDICO
                );
    }

    /**
     * Busca una especialidad mediante su identificador.
     */
    @Override
    @Transactional(readOnly = true)
    public Optional<Especialidad> buscarPorId(
            Long idEspecialidad
    ) {
        return especialidadRepository.findById(idEspecialidad);
    }

    /**
     * Guarda una especialidad nueva o actualiza
     * una especialidad existente.
     *
     * Se conserva este método original porque
     * otros casos de uso pueden depender de él.
     */
    @Override
    @Transactional
    public Especialidad guardar(
            Especialidad especialidad
    ) {
        return especialidadRepository.save(especialidad);
    }

    // =====================================================
    // CU-14 - LISTADO ADMINISTRATIVO
    // =====================================================

    /**
     * Lista las especialidades con filtros y paginación.
     */
    @Override
    @Transactional(readOnly = true)
    public Page<Especialidad> buscarParaMantenimiento(
            String nombre,
            Boolean estado,
            Pageable pageable
    ) {

        if (pageable == null) {
            throw new IllegalArgumentException(
                    "La paginación es obligatoria."
            );
        }

        String nombreFiltro =
                nombre == null || nombre.isBlank()
                        ? null
                        : nombre.trim();

        return especialidadRepository.buscarParaMantenimiento(
                nombreFiltro,
                estado,
                pageable
        );
    }

    // =====================================================
    // CU-14 - CREAR ESPECIALIDAD
    // =====================================================

    @Override
    @Transactional
    public Especialidad crearParaMantenimiento(
            String nombre,
            String descripcion,
            Long idAdministrador
    ) {

        Usuario administrador =
                validarAdministrador(idAdministrador);

        String nombreLimpio = limpiarObligatorio(
                nombre,
                "El nombre de la especialidad es obligatorio."
        );

        String descripcionLimpia = limpiarObligatorio(
                descripcion,
                "La descripción de la especialidad es obligatoria."
        );

        if (especialidadRepository
                .existsByNombreEspecialidadIgnoreCase(nombreLimpio)) {

            throw new IllegalStateException(
                    "Ya existe una especialidad con ese nombre."
            );
        }

        Especialidad especialidad = new Especialidad();

        especialidad.setNombreEspecialidad(nombreLimpio);
        especialidad.setDescripcion(descripcionLimpia);
        especialidad.setEstado(true);

        especialidad.validarParaMantenimiento();

        Especialidad guardada =
                especialidadRepository.saveAndFlush(especialidad);

        registrarAuditoria(
                administrador,
                "ESPECIALIDAD_CREADA",
                guardada,
                "Se creó la especialidad: "
                        + guardada.getNombreEspecialidad()
        );

        return guardada;
    }

    // =====================================================
    // CU-14 - ACTUALIZAR ESPECIALIDAD
    // =====================================================

    @Override
    @Transactional
    public Especialidad actualizarParaMantenimiento(
            Long idEspecialidad,
            String nombre,
            String descripcion,
            Long idAdministrador
    ) {

        Usuario administrador =
                validarAdministrador(idAdministrador);

        Especialidad especialidad =
                obtenerEspecialidad(idEspecialidad);

        String nombreLimpio = limpiarObligatorio(
                nombre,
                "El nombre de la especialidad es obligatorio."
        );

        String descripcionLimpia = limpiarObligatorio(
                descripcion,
                "La descripción de la especialidad es obligatoria."
        );

        if (especialidadRepository
                .existsByNombreEspecialidadIgnoreCaseAndIdEspecialidadNot(
                        nombreLimpio,
                        idEspecialidad
                )) {

            throw new IllegalStateException(
                    "Otra especialidad ya utiliza ese nombre."
            );
        }

        String nombreAnterior =
                especialidad.getNombreEspecialidad();

        String descripcionAnterior =
                especialidad.getDescripcion();

        especialidad.setNombreEspecialidad(nombreLimpio);
        especialidad.setDescripcion(descripcionLimpia);

        especialidad.validarParaMantenimiento();

        Especialidad actualizada =
                especialidadRepository.saveAndFlush(especialidad);

        registrarAuditoria(
                administrador,
                "ESPECIALIDAD_ACTUALIZADA",
                actualizada,
                "Se actualizó la especialidad. "
                        + "Nombre anterior: " + nombreAnterior
                        + ". Nombre nuevo: " + nombreLimpio
                        + ". Descripción anterior: " + descripcionAnterior
                        + ". Descripción nueva: " + descripcionLimpia
        );

        return actualizada;
    }

    // =====================================================
    // CU-14 - DESACTIVAR ESPECIALIDAD
    // =====================================================

    @Override
    @Transactional
    public void desactivarParaMantenimiento(
            Long idEspecialidad,
            Long idAdministrador
    ) {

        Usuario administrador =
                validarAdministrador(idAdministrador);

        Especialidad especialidad =
                obtenerEspecialidad(idEspecialidad);

        if (!especialidad.estaActiva()) {
            throw new IllegalStateException(
                    "La especialidad ya se encuentra inactiva."
            );
        }

        especialidad.desactivar();

        especialidadRepository.saveAndFlush(especialidad);

        registrarAuditoria(
                administrador,
                "ESPECIALIDAD_DESACTIVADA",
                especialidad,
                "Se desactivó la especialidad: "
                        + especialidad.getNombreEspecialidad()
        );
    }

    // =====================================================
    // CU-14 - REACTIVAR ESPECIALIDAD
    // =====================================================

    @Override
    @Transactional
    public void reactivarParaMantenimiento(
            Long idEspecialidad,
            Long idAdministrador
    ) {

        Usuario administrador =
                validarAdministrador(idAdministrador);

        Especialidad especialidad =
                obtenerEspecialidad(idEspecialidad);

        if (especialidad.estaActiva()) {
            throw new IllegalStateException(
                    "La especialidad ya se encuentra activa."
            );
        }

        if (especialidad.getDescripcion() == null
                || especialidad.getDescripcion().isBlank()) {

            throw new IllegalStateException(
                    "Debe registrar una descripción antes "
                            + "de reactivar esta especialidad."
            );
        }

        especialidad.validarParaMantenimiento();
        especialidad.activar();

        especialidadRepository.saveAndFlush(especialidad);

        registrarAuditoria(
                administrador,
                "ESPECIALIDAD_REACTIVADA",
                especialidad,
                "Se reactivó la especialidad: "
                        + especialidad.getNombreEspecialidad()
        );
    }

    // =====================================================
    // CU-14 - CONSULTAR ESPECIALIDAD
    // =====================================================

    private Especialidad obtenerEspecialidad(
            Long idEspecialidad
    ) {

        if (idEspecialidad == null || idEspecialidad <= 0) {
            throw new IllegalArgumentException(
                    "El identificador de la especialidad no es válido."
            );
        }

        return especialidadRepository.findById(idEspecialidad)
                .orElseThrow(() ->
                        new IllegalStateException(
                                "La especialidad seleccionada no existe."
                        )
                );
    }

    // =====================================================
    // CU-14 - VALIDAR ADMINISTRADOR DESDE POSTGRESQL
    // =====================================================

    private Usuario validarAdministrador(
            Long idAdministrador
    ) {

        if (idAdministrador == null || idAdministrador <= 0) {
            throw new IllegalStateException(
                    "No existe una sesión administrativa válida."
            );
        }

        Usuario administrador =
                usuarioRepository.findById(idAdministrador)
                        .orElseThrow(() ->
                                new IllegalStateException(
                                        "El administrador no existe."
                                )
                        );

        if (!Boolean.TRUE.equals(administrador.getEstado())) {
            throw new IllegalStateException(
                    "El administrador está inactivo."
            );
        }

        if (administrador.getRol() == null
                || administrador.getRol().getNombreRol() == null
                || !ROL_ADMINISTRADOR.equalsIgnoreCase(
                administrador.getRol().getNombreRol()
        )) {

            throw new IllegalStateException(
                    "No tiene permisos para mantener especialidades."
            );
        }

        if (administrador.getSucursal() == null
                || administrador.getSucursal().getIdSucursal() == null
                || !Boolean.TRUE.equals(
                administrador.getSucursal().getEstado()
        )) {

            throw new IllegalStateException(
                    "El administrador no tiene una sucursal activa asignada."
            );
        }

        return administrador;
    }

    // =====================================================
    // CU-14 - LIMPIAR CAMPOS OBLIGATORIOS
    // =====================================================

    private String limpiarObligatorio(
            String valor,
            String mensaje
    ) {

        if (valor == null || valor.isBlank()) {
            throw new IllegalStateException(mensaje);
        }

        return valor.trim();
    }

    // =====================================================
    // CU-14 - REGISTRAR AUDITORÍA
    // =====================================================

    private void registrarAuditoria(
            Usuario administrador,
            String accion,
            Especialidad especialidad,
            String descripcion
    ) {

        auditoriaService.registrar(
                administrador.getIdUsuario(),
                administrador.getNombreUsuario(),
                administrador.getRol().getNombreRol(),
                administrador.getSucursal().getIdSucursal(),
                administrador.getSucursal().getNombreSucursal(),
                MODULO_AUDITORIA,
                accion,
                "ESPECIALIDAD",
                especialidad.getIdEspecialidad(),
                descripcion
        );
    }
}
