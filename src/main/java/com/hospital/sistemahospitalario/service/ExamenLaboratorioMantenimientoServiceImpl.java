
package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.model.ExamenLaboratorio;
import com.hospital.sistemahospitalario.model.Laboratorio;
import com.hospital.sistemahospitalario.model.Usuario;

import com.hospital.sistemahospitalario.repository.ExamenLaboratorioRepository;
import com.hospital.sistemahospitalario.repository.LaboratorioRepository;
import com.hospital.sistemahospitalario.repository.UsuarioRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Locale;

/**
 * =========================================================
 * CU-14 - IMPLEMENTACIÓN: MANTENIMIENTO DE EXÁMENES
 * =========================================================
 *
 * Sistema Hospitalario Jboror.
 *
 * Administra el catálogo de exámenes de laboratorio.
 *
 * REGLAS DE NEGOCIO:
 *
 * - Código obligatorio y único.
 * - Nombre obligatorio, máximo 200 caracteres.
 * - No duplicar nombres de exámenes activos.
 * - Descripción opcional, máximo 500 caracteres.
 * - Precio obligatorio y mayor a cero.
 * - Precio con precisión 10,2.
 * - Unidad de medida opcional.
 * - Rango de referencia opcional.
 * - Laboratorio obligatorio y activo.
 * - Estado inicial activo.
 * - Desactivación lógica.
 *
 * SEGURIDAD:
 *
 * - Valida al Administrador desde PostgreSQL.
 * - Verifica usuario y sucursal activos.
 * - Registra operaciones en auditoría.
 *
 * COMPATIBILIDAD:
 *
 * - Conserva ExamenLaboratorio del CU-08.
 * - No modifica órdenes de laboratorio.
 * - No modifica resultados del CU-09.
 * - No modifica precios históricos del CU-10.
 *
 * =========================================================
 */
@Service
public class ExamenLaboratorioMantenimientoServiceImpl
        implements ExamenLaboratorioMantenimientoService {

    // =====================================================
    // CONSTANTES
    // =====================================================

    private static final String ROL_ADMINISTRADOR =
            "Administrador";

    private static final String MODULO_AUDITORIA =
            "CATALOGOS";

    private static final String ENTIDAD_AUDITORIA =
            "EXAMEN_LABORATORIO";

    // =====================================================
    // DEPENDENCIAS
    // =====================================================

    private final ExamenLaboratorioRepository examenRepository;

    private final LaboratorioRepository laboratorioRepository;

    private final UsuarioRepository usuarioRepository;

    private final AuditoriaService auditoriaService;

    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    public ExamenLaboratorioMantenimientoServiceImpl(
            ExamenLaboratorioRepository examenRepository,
            LaboratorioRepository laboratorioRepository,
            UsuarioRepository usuarioRepository,
            AuditoriaService auditoriaService
    ) {

        this.examenRepository = examenRepository;
        this.laboratorioRepository = laboratorioRepository;
        this.usuarioRepository = usuarioRepository;
        this.auditoriaService = auditoriaService;
    }

    // =====================================================
    // CU-14 - LISTAR CON FILTROS Y PAGINACIÓN
    //
    // El texto siempre se convierte en un patrón LIKE.
    //
    // Sin búsqueda:
    // %
    //
    // Con búsqueda:
    // %hemograma%
    //
    // Se utilizan consultas separadas para evitar
    // problemas de PostgreSQL con parámetros NULL.
    // =====================================================

    @Override
    @Transactional(readOnly = true)
    public Page<ExamenLaboratorio> listar(
            String texto,
            Boolean activo,
            Pageable pageable
    ) {

        if (pageable == null) {
            throw new IllegalArgumentException(
                    "La paginación es obligatoria."
            );
        }

        // =================================================
        // PREPARAR FILTRO DE BÚSQUEDA
        // =================================================

        String filtro = texto == null || texto.isBlank()
                ? "%"
                : "%" + texto.trim().toLowerCase(Locale.ROOT) + "%";

        // =================================================
        // TODOS LOS ESTADOS
        // =================================================

        if (activo == null) {

            return examenRepository.buscarParaMantenimiento(
                    filtro,
                    pageable
            );
        }

        // =================================================
        // FILTRAR ACTIVOS O INACTIVOS
        // =================================================

        return examenRepository.buscarParaMantenimientoPorEstado(
                filtro,
                activo,
                pageable
        );
    }

    // =====================================================
    // CU-14 - BUSCAR EXAMEN POR ID
    // =====================================================

    @Override
    @Transactional(readOnly = true)
    public ExamenLaboratorio buscarPorId(
            Long idExamenLaboratorio
    ) {

        return obtenerExamen(idExamenLaboratorio);
    }

    // =====================================================
    // CU-14 - CREAR EXAMEN
    // =====================================================

    @Override
    @Transactional
    public ExamenLaboratorio crear(
            String codigo,
            String nombre,
            String descripcion,
            BigDecimal precio,
            String unidadMedida,
            String rangoReferencia,
            Long idLaboratorio,
            Long idUsuario
    ) {

        Usuario administrador =
                validarAdministrador(idUsuario);

        Laboratorio laboratorio =
                validarLaboratorioActivo(idLaboratorio);

        ExamenLaboratorio examen =
                new ExamenLaboratorio();

        asignarDatos(
                examen,
                codigo,
                nombre,
                descripcion,
                precio,
                unidadMedida,
                rangoReferencia,
                laboratorio
        );

        examen.setActivo(true);

        validarDatosMantenimiento(examen);

        validarCodigoDuplicado(
                examen.getCodigo(),
                null
        );

        validarNombreDuplicado(
                examen.getNombre(),
                null
        );

        ExamenLaboratorio guardado =
                examenRepository.saveAndFlush(examen);

        registrarAuditoria(
                administrador,
                "EXAMEN_LABORATORIO_CREADO",
                guardado,
                "Se creó el examen: "
                        + guardado.getNombre()
                        + ". Código: " + guardado.getCodigo()
                        + ". Precio: Q" + guardado.getPrecio()
                        + ". Laboratorio: " + laboratorio.getNombre()
        );

        return guardado;
    }

    // =====================================================
    // CU-14 - ACTUALIZAR EXAMEN
    // =====================================================

    @Override
    @Transactional
    public ExamenLaboratorio actualizar(
            Long idExamenLaboratorio,
            String codigo,
            String nombre,
            String descripcion,
            BigDecimal precio,
            String unidadMedida,
            String rangoReferencia,
            Long idLaboratorio,
            Long idUsuario
    ) {

        Usuario administrador =
                validarAdministrador(idUsuario);

        ExamenLaboratorio examen =
                obtenerExamen(idExamenLaboratorio);

        Laboratorio laboratorio =
                validarLaboratorioActivo(idLaboratorio);

        String nombreAnterior = examen.getNombre();
        String codigoAnterior = examen.getCodigo();
        BigDecimal precioAnterior = examen.getPrecio();

        Long laboratorioAnterior =
                examen.getLaboratorio() == null
                        ? null
                        : examen.getLaboratorio().getIdLaboratorio();

        asignarDatos(
                examen,
                codigo,
                nombre,
                descripcion,
                precio,
                unidadMedida,
                rangoReferencia,
                laboratorio
        );

        validarDatosMantenimiento(examen);

        validarCodigoDuplicado(
                examen.getCodigo(),
                idExamenLaboratorio
        );

        if (examen.estaActivo()) {

            validarNombreDuplicado(
                    examen.getNombre(),
                    idExamenLaboratorio
            );
        }

        ExamenLaboratorio actualizado =
                examenRepository.saveAndFlush(examen);

        registrarAuditoria(
                administrador,
                "EXAMEN_LABORATORIO_ACTUALIZADO",
                actualizado,
                "Se actualizó el examen. "
                        + "Nombre anterior: " + nombreAnterior
                        + ". Nombre nuevo: " + actualizado.getNombre()
                        + ". Código anterior: " + codigoAnterior
                        + ". Código nuevo: " + actualizado.getCodigo()
                        + ". Precio anterior: Q" + precioAnterior
                        + ". Precio nuevo: Q" + actualizado.getPrecio()
                        + ". Laboratorio anterior: " + laboratorioAnterior
                        + ". Laboratorio nuevo: " + laboratorio.getIdLaboratorio()
        );

        return actualizado;
    }

    // =====================================================
    // CU-14 - ACTIVAR EXAMEN
    // =====================================================

    @Override
    @Transactional
    public void activar(
            Long idExamenLaboratorio,
            Long idUsuario
    ) {

        Usuario administrador =
                validarAdministrador(idUsuario);

        ExamenLaboratorio examen =
                obtenerExamen(idExamenLaboratorio);

        if (examen.estaActivo()) {
            throw new IllegalStateException(
                    "El examen ya se encuentra activo."
            );
        }

        if (examen.getLaboratorio() == null) {
            throw new IllegalStateException(
                    "El examen no tiene un laboratorio asignado."
            );
        }

        validarLaboratorioActivo(
                examen.getLaboratorio().getIdLaboratorio()
        );

        validarDatosMantenimiento(examen);

        validarNombreDuplicado(
                examen.getNombre(),
                idExamenLaboratorio
        );

        examen.activar();

        examenRepository.saveAndFlush(examen);

        registrarAuditoria(
                administrador,
                "EXAMEN_LABORATORIO_ACTIVADO",
                examen,
                "Se activó el examen: "
                        + examen.getNombre()
        );
    }

    // =====================================================
    // CU-14 - DESACTIVAR EXAMEN
    //
    // Eliminación lógica.
    // No se eliminan órdenes ni resultados históricos.
    // =====================================================

    @Override
    @Transactional
    public void desactivar(
            Long idExamenLaboratorio,
            Long idUsuario
    ) {

        Usuario administrador =
                validarAdministrador(idUsuario);

        ExamenLaboratorio examen =
                obtenerExamen(idExamenLaboratorio);

        if (!examen.estaActivo()) {
            throw new IllegalStateException(
                    "El examen ya se encuentra inactivo."
            );
        }

        examen.inactivar();

        examenRepository.saveAndFlush(examen);

        registrarAuditoria(
                administrador,
                "EXAMEN_LABORATORIO_DESACTIVADO",
                examen,
                "Se desactivó el examen: "
                        + examen.getNombre()
                        + ". Código: " + examen.getCodigo()
        );
    }

    // =====================================================
    // OBTENER EXAMEN
    // =====================================================

    private ExamenLaboratorio obtenerExamen(
            Long idExamenLaboratorio
    ) {

        if (idExamenLaboratorio == null
                || idExamenLaboratorio <= 0) {

            throw new IllegalArgumentException(
                    "El identificador del examen no es válido."
            );
        }

        return examenRepository.findById(idExamenLaboratorio)
                .orElseThrow(() ->
                        new IllegalStateException(
                                "El examen seleccionado no existe."
                        )
                );
    }

    // =====================================================
    // VALIDAR LABORATORIO ACTIVO
    // =====================================================

    private Laboratorio validarLaboratorioActivo(
            Long idLaboratorio
    ) {

        if (idLaboratorio == null || idLaboratorio <= 0) {
            throw new IllegalStateException(
                    "Debe seleccionar un laboratorio."
            );
        }

        Laboratorio laboratorio =
                laboratorioRepository.findById(idLaboratorio)
                        .orElseThrow(() ->
                                new IllegalStateException(
                                        "El laboratorio seleccionado no existe."
                                )
                        );

        if (!laboratorio.estaActivo()) {
            throw new IllegalStateException(
                    "Debe seleccionar un laboratorio activo."
            );
        }

        return laboratorio;
    }

    // =====================================================
    // ASIGNAR DATOS DEL EXAMEN
    // =====================================================

    private void asignarDatos(
            ExamenLaboratorio examen,
            String codigo,
            String nombre,
            String descripcion,
            BigDecimal precio,
            String unidadMedida,
            String rangoReferencia,
            Laboratorio laboratorio
    ) {

        examen.setCodigo(
                codigo == null
                        ? null
                        : codigo.trim().toUpperCase(Locale.ROOT)
        );

        examen.setNombre(
                nombre == null
                        ? null
                        : nombre.trim()
        );

        examen.setDescripcion(
                descripcion == null || descripcion.isBlank()
                        ? null
                        : descripcion.trim()
        );

        examen.setPrecio(precio);

        examen.setUnidadMedida(
                unidadMedida == null || unidadMedida.isBlank()
                        ? null
                        : unidadMedida.trim()
        );

        examen.setRangoReferencia(
                rangoReferencia == null || rangoReferencia.isBlank()
                        ? null
                        : rangoReferencia.trim()
        );

        examen.setLaboratorio(laboratorio);
    }

    // =====================================================
    // VALIDACIONES DEL MANTENIMIENTO
    // =====================================================

    private void validarDatosMantenimiento(
            ExamenLaboratorio examen
    ) {

        // Conserva las validaciones existentes de
        // ExamenLaboratorio utilizadas en CU anteriores.

        examen.validar();

        // CU-14: descripción máximo 500 caracteres.

        if (examen.getDescripcion() != null
                && examen.getDescripcion().length() > 500) {

            throw new IllegalStateException(
                    "La descripción del examen no puede superar "
                            + "los 500 caracteres."
            );
        }

        // CU-14: laboratorio obligatorio.

        if (examen.getLaboratorio() == null) {

            throw new IllegalStateException(
                    "Debe seleccionar un laboratorio."
            );
        }

        // El laboratorio activo se comprueba
        // adicionalmente mediante validarLaboratorioActivo().
    }

    // =====================================================
    // VALIDAR CÓDIGO DUPLICADO
    // =====================================================

    private void validarCodigoDuplicado(
            String codigo,
            Long idExamenLaboratorio
    ) {

        boolean duplicado;

        if (idExamenLaboratorio == null) {

            duplicado = examenRepository
                    .existsByCodigoIgnoreCase(codigo);

        } else {

            duplicado = examenRepository
                    .existsByCodigoIgnoreCaseAndIdExamenLaboratorioNot(
                            codigo,
                            idExamenLaboratorio
                    );
        }

        if (duplicado) {

            throw new IllegalStateException(
                    "Ya existe un examen con el código "
                            + codigo + "."
            );
        }
    }

    // =====================================================
    // VALIDAR NOMBRE ACTIVO DUPLICADO
    // =====================================================

    private void validarNombreDuplicado(
            String nombre,
            Long idExamenLaboratorio
    ) {

        boolean duplicado;

        if (idExamenLaboratorio == null) {

            duplicado = examenRepository
                    .existsByNombreIgnoreCaseAndActivoTrue(
                            nombre
                    );

        } else {

            duplicado = examenRepository
                    .existsByNombreIgnoreCaseAndActivoTrueAndIdExamenLaboratorioNot(
                            nombre,
                            idExamenLaboratorio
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
                    "No tiene permisos para mantener exámenes de laboratorio."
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
            ExamenLaboratorio examen,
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
                ENTIDAD_AUDITORIA,
                examen.getIdExamenLaboratorio(),
                descripcion
        );
    }
}
