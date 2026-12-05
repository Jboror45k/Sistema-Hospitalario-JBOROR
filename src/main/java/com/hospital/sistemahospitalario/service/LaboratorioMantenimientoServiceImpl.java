
package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.model.Laboratorio;
import com.hospital.sistemahospitalario.model.Usuario;

import com.hospital.sistemahospitalario.repository.LaboratorioRepository;
import com.hospital.sistemahospitalario.repository.UsuarioRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * =========================================================
 * CU-14 - IMPLEMENTACIÓN: MANTENIMIENTO DE LABORATORIOS
 * =========================================================
 *
 * Administra el catálogo de laboratorios del hospital.
 *
 * REGLAS DE NEGOCIO:
 *
 * - Nombre obligatorio, máximo 200 caracteres.
 * - Descripción opcional, máximo 500 caracteres.
 * - Estado inicial activo.
 * - No duplicar nombres de laboratorios activos.
 * - Desactivación lógica, sin eliminar registros.
 *
 * SEGURIDAD:
 *
 * - Valida al Administrador desde PostgreSQL.
 * - Verifica usuario y sucursal activos.
 * - Registra las operaciones en auditoría.
 *
 * COMPATIBILIDAD:
 *
 * - No modifica LaboratorioService del CU-09.
 * - No modifica órdenes ni resultados clínicos.
 *
 * =========================================================
 */
@Service
public class LaboratorioMantenimientoServiceImpl
        implements LaboratorioMantenimientoService {

    // =====================================================
    // CONSTANTES
    // =====================================================

    private static final String ROL_ADMINISTRADOR =
            "Administrador";

    private static final String MODULO_AUDITORIA =
            "CATALOGOS";

    // =====================================================
    // DEPENDENCIAS
    // =====================================================

    private final LaboratorioRepository laboratorioRepository;

    private final UsuarioRepository usuarioRepository;

    private final AuditoriaService auditoriaService;

    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    public LaboratorioMantenimientoServiceImpl(
            LaboratorioRepository laboratorioRepository,
            UsuarioRepository usuarioRepository,
            AuditoriaService auditoriaService
    ) {

        this.laboratorioRepository = laboratorioRepository;
        this.usuarioRepository = usuarioRepository;
        this.auditoriaService = auditoriaService;
    }

    // =====================================================
    // LISTAR LABORATORIOS ACTIVOS
    // =====================================================

    @Override
    @Transactional(readOnly = true)
    public List<Laboratorio> listarActivos() {

        return laboratorioRepository
                .findByEstadoTrueOrderByNombreAsc();
    }

    // =====================================================
    // BUSCAR POR IDENTIFICADOR
    // =====================================================

    @Override
    @Transactional(readOnly = true)
    public Optional<Laboratorio> buscarPorId(
            Long idLaboratorio
    ) {

        if (idLaboratorio == null || idLaboratorio <= 0) {
            return Optional.empty();
        }

        return laboratorioRepository.findById(idLaboratorio);
    }

    // =====================================================
    // LISTADO ADMINISTRATIVO
    // =====================================================

        @Override
        @Transactional(readOnly = true)
        public Page<Laboratorio> buscarParaMantenimiento(
                String nombre,
                Boolean estado,
                Pageable pageable
    ) {

            if (pageable == null) {
                throw new IllegalArgumentException(
                        "La paginación es obligatoria."
                );
            }

            // Preparar el filtro de nombre.
            boolean filtrarNombre =
                    nombre != null && !nombre.isBlank();

            String nombreFiltro = filtrarNombre
                    ? "%" + nombre.trim().toLowerCase(java.util.Locale.ROOT) + "%"
                    : "%";

            // Preparar el filtro de estado.
            boolean filtrarEstado = estado != null;

            return laboratorioRepository.buscarParaMantenimiento(
                    nombreFiltro,
                    estado,
                    filtrarNombre,
                    filtrarEstado,
                    pageable
            );
        }


        // =====================================================
    // CREAR LABORATORIO
    // =====================================================

    @Override
    @Transactional
    public Laboratorio crearParaMantenimiento(
            String nombre,
            String descripcion,
            Long idAdministrador
    ) {

        Usuario administrador =
                validarAdministrador(idAdministrador);

        Laboratorio laboratorio = new Laboratorio();

        laboratorio.setNombre(nombre);
        laboratorio.setDescripcion(descripcion);
        laboratorio.setEstado(true);

        laboratorio.validarParaMantenimiento();

        validarNombreDuplicado(
                laboratorio.getNombre(),
                null
        );

        Laboratorio guardado =
                laboratorioRepository.saveAndFlush(laboratorio);

        registrarAuditoria(
                administrador,
                "LABORATORIO_CREADO",
                guardado,
                "Se creó el laboratorio: " + guardado.getNombre()
        );

        return guardado;
    }

    // =====================================================
    // ACTUALIZAR LABORATORIO
    // =====================================================

    @Override
    @Transactional
    public Laboratorio actualizarParaMantenimiento(
            Long idLaboratorio,
            String nombre,
            String descripcion,
            Long idAdministrador
    ) {

        Usuario administrador =
                validarAdministrador(idAdministrador);

        Laboratorio laboratorio =
                obtenerLaboratorio(idLaboratorio);

        String nombreAnterior = laboratorio.getNombre();
        String descripcionAnterior = laboratorio.getDescripcion();

        laboratorio.setNombre(nombre);
        laboratorio.setDescripcion(descripcion);

        laboratorio.validarParaMantenimiento();

        if (laboratorio.estaActivo()) {

            validarNombreDuplicado(
                    laboratorio.getNombre(),
                    idLaboratorio
            );
        }

        Laboratorio actualizado =
                laboratorioRepository.saveAndFlush(laboratorio);

        registrarAuditoria(
                administrador,
                "LABORATORIO_ACTUALIZADO",
                actualizado,
                "Se actualizó el laboratorio. "
                        + "Nombre anterior: " + nombreAnterior
                        + ". Nombre nuevo: " + actualizado.getNombre()
                        + ". Descripción anterior: " + descripcionAnterior
                        + ". Descripción nueva: " + actualizado.getDescripcion()
        );

        return actualizado;
    }

    // =====================================================
    // DESACTIVAR LABORATORIO
    // =====================================================

    @Override
    @Transactional
    public void desactivarParaMantenimiento(
            Long idLaboratorio,
            Long idAdministrador
    ) {

        Usuario administrador =
                validarAdministrador(idAdministrador);

        Laboratorio laboratorio =
                obtenerLaboratorio(idLaboratorio);

        if (!laboratorio.estaActivo()) {
            throw new IllegalStateException(
                    "El laboratorio ya se encuentra inactivo."
            );
        }

        laboratorio.desactivar();

        laboratorioRepository.saveAndFlush(laboratorio);

        registrarAuditoria(
                administrador,
                "LABORATORIO_DESACTIVADO",
                laboratorio,
                "Se desactivó el laboratorio: "
                        + laboratorio.getNombre()
        );
    }

    // =====================================================
    // REACTIVAR LABORATORIO
    // =====================================================

    @Override
    @Transactional
    public void reactivarParaMantenimiento(
            Long idLaboratorio,
            Long idAdministrador
    ) {

        Usuario administrador =
                validarAdministrador(idAdministrador);

        Laboratorio laboratorio =
                obtenerLaboratorio(idLaboratorio);

        if (laboratorio.estaActivo()) {
            throw new IllegalStateException(
                    "El laboratorio ya se encuentra activo."
            );
        }

        laboratorio.validarParaMantenimiento();

        validarNombreDuplicado(
                laboratorio.getNombre(),
                idLaboratorio
        );

        laboratorio.activar();

        laboratorioRepository.saveAndFlush(laboratorio);

        registrarAuditoria(
                administrador,
                "LABORATORIO_REACTIVADO",
                laboratorio,
                "Se reactivó el laboratorio: "
                        + laboratorio.getNombre()
        );
    }

    // =====================================================
    // OBTENER LABORATORIO
    // =====================================================

    private Laboratorio obtenerLaboratorio(
            Long idLaboratorio
    ) {

        if (idLaboratorio == null || idLaboratorio <= 0) {
            throw new IllegalArgumentException(
                    "El identificador del laboratorio no es válido."
            );
        }

        return laboratorioRepository.findById(idLaboratorio)
                .orElseThrow(() ->
                        new IllegalStateException(
                                "El laboratorio seleccionado no existe."
                        )
                );
    }

    // =====================================================
    // VALIDAR NOMBRES DUPLICADOS
    // =====================================================

    private void validarNombreDuplicado(
            String nombre,
            Long idLaboratorio
    ) {

        boolean duplicado;

        if (idLaboratorio == null) {

            duplicado = laboratorioRepository
                    .existsByNombreIgnoreCaseAndEstadoTrue(nombre);

        } else {

            duplicado = laboratorioRepository
                    .existsByNombreIgnoreCaseAndEstadoTrueAndIdLaboratorioNot(
                            nombre,
                            idLaboratorio
                    );
        }

        if (duplicado) {
            throw new IllegalStateException(
                    "Ya existe un registro con el nombre "
                            + nombre
                            + " en este catálogo."
            );
        }
    }

    // =====================================================
    // VALIDAR ADMINISTRADOR DESDE POSTGRESQL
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
                    "No tiene permisos para mantener laboratorios."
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
    // REGISTRAR AUDITORÍA
    // =====================================================

    private void registrarAuditoria(
            Usuario administrador,
            String accion,
            Laboratorio laboratorio,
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
                "LABORATORIO",
                laboratorio.getIdLaboratorio(),
                descripcion
        );
    }
}
