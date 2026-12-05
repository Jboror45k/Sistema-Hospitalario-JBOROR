package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.model.DetalleOrdenLaboratorio;
import com.hospital.sistemahospitalario.model.OrdenLaboratorio;
import com.hospital.sistemahospitalario.model.Usuario;

import com.hospital.sistemahospitalario.repository.DetalleOrdenLaboratorioRepository;
import com.hospital.sistemahospitalario.repository.OrdenLaboratorioRepository;
import com.hospital.sistemahospitalario.repository.UsuarioRepository;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * =========================================================
 * SERVICE: LaboratorioService
 * =========================================================
 *
 * CU-09 - GESTIÓN DE LABORATORIO
 *
 * Responsable de:
 *
 * - Validar al laboratorista autenticado.
 * - Validar estado activo.
 * - Validar rol Laboratorista.
 * - Validar sucursal.
 * - Listar órdenes únicamente de su sucursal.
 * - Filtrar órdenes por estado.
 * - Filtrar por paciente.
 * - Filtrar por médico.
 * - Consultar una orden de forma segura.
 * - Listar los exámenes de la orden.
 * - Calcular el monto total.
 * - Impedir procesamiento de órdenes externas.
 * - Impedir toma de muestras antes del pago.
 *
 * IMPORTANTE:
 *
 * CU-16 todavía no está implementado.
 *
 * Por lo tanto, este Service NO simula ni confirma pagos.
 *
 * Mientras una orden permanezca PENDIENTE,
 * laboratorio puede visualizarla, pero NO puede
 * registrar resultados ni proceder con el flujo interno.
 *
 * =========================================================
 */
@Service
public class LaboratorioService {

    // =====================================================
    // CONSTANTES
    // =====================================================

    private static final String ROL_LABORATORISTA =
            "Laboratorista";

    private static final String MENSAJE_PAGO_PENDIENTE =
            "El pago debe estar completado antes de proceder "
                    + "con la toma de muestras.";

    // =====================================================
    // DEPENDENCIAS
    // =====================================================

    private final UsuarioRepository usuarioRepository;

    private final OrdenLaboratorioRepository
            ordenLaboratorioRepository;

    private final DetalleOrdenLaboratorioRepository
            detalleOrdenLaboratorioRepository;

    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    public LaboratorioService(
            UsuarioRepository usuarioRepository,
            OrdenLaboratorioRepository ordenLaboratorioRepository,
            DetalleOrdenLaboratorioRepository detalleOrdenLaboratorioRepository
    ) {

        this.usuarioRepository =
                usuarioRepository;

        this.ordenLaboratorioRepository =
                ordenLaboratorioRepository;

        this.detalleOrdenLaboratorioRepository =
                detalleOrdenLaboratorioRepository;
    }

    // =====================================================
    // VALIDAR LABORATORISTA AUTENTICADO
    // =====================================================

    @Transactional(
            readOnly = true
    )
    public Usuario validarLaboratoristaAutenticado(
            Long idLaboratorista,
            Long idSucursal
    ) {

        // =================================================
        // IDs
        // =================================================

        validarId(
                idLaboratorista,
                "laboratorista"
        );

        validarId(
                idSucursal,
                "sucursal"
        );

        // =================================================
        // USUARIO
        // =================================================

        Usuario usuario =
                usuarioRepository
                        .findById(
                                idLaboratorista
                        )
                        .orElseThrow(
                                () ->
                                        new IllegalStateException(
                                                "El usuario autenticado "
                                                        + "no existe."
                                        )
                        );

        // =================================================
        // ESTADO ACTIVO
        // =================================================

        if (!Boolean.TRUE.equals(
                usuario.getEstado()
        )) {

            throw new IllegalStateException(
                    "El usuario de laboratorio "
                            + "se encuentra inactivo."
            );
        }

        // =================================================
        // ROL
        // =================================================

        if (usuario.getRol() == null
                ||
                usuario.getRol()
                        .getNombreRol() == null
                ||
                usuario.getRol()
                        .getNombreRol()
                        .isBlank()) {

            throw new IllegalStateException(
                    "El usuario no tiene un rol válido."
            );
        }

        String nombreRol =
                usuario.getRol()
                        .getNombreRol()
                        .trim();

        if (!ROL_LABORATORISTA
                .equalsIgnoreCase(
                        nombreRol
                )) {

            throw new IllegalStateException(
                    "El usuario autenticado no tiene "
                            + "permisos de Laboratorista."
            );
        }

        // =================================================
        // SUCURSAL
        // =================================================

        if (usuario.getSucursal() == null
                ||
                usuario.getSucursal()
                        .getIdSucursal() == null) {

            throw new IllegalStateException(
                    "El laboratorista no tiene "
                            + "una sucursal asignada."
            );
        }

        if (!Objects.equals(
                usuario.getSucursal()
                        .getIdSucursal(),
                idSucursal
        )) {

            throw new IllegalStateException(
                    "La sucursal de la sesión no coincide "
                            + "con la sucursal del laboratorista."
            );
        }

        return usuario;
    }

    // =====================================================
    // CU-09
    // LISTAR ÓRDENES CON FILTROS
    //
    // Los filtros pueden combinarse:
    //
    // - Estado.
    // - Paciente.
    // - Médico.
    //
    // Siempre se fuerza la sucursal del laboratorista.
    // =====================================================

    @Transactional(
            readOnly = true
    )
    public List<OrdenLaboratorio> listarOrdenes(
            Long idLaboratorista,
            Long idSucursal,
            OrdenLaboratorio.EstadoOrdenLaboratorio estado,
            String paciente,
            String medico
    ) {

        // =================================================
        // SEGURIDAD
        // =================================================

        validarLaboratoristaAutenticado(
                idLaboratorista,
                idSucursal
        );

        // =================================================
        // LIMPIAR FILTROS
        // =================================================

        String pacienteLimpio =
                limpiarFiltro(
                        paciente
                );

        String medicoLimpio =
                limpiarFiltro(
                        medico
                );

        /*
         * Si el usuario escribe únicamente números en
         * el filtro de paciente, lo interpretamos como DPI.
         *
         * RN-GLOBAL-001:
         * exactamente 13 dígitos.
         */
        if (pacienteLimpio != null
                &&
                pacienteLimpio.matches(
                        "\\d+"
                )) {

            validarDpi(
                    pacienteLimpio
            );
        }

        // =================================================
        // SUCURSAL OBLIGATORIA
        // =================================================

        Specification<OrdenLaboratorio> specification =
                (root, query, cb) ->
                        cb.equal(
                                root.get(
                                                "cita"
                                        )
                                        .get(
                                                "sucursal"
                                        )
                                        .get(
                                                "idSucursal"
                                        ),
                                idSucursal
                        );

        // =================================================
        // ESTADO
        // =================================================

        if (estado != null) {

            specification =
                    specification.and(
                            (root, query, cb) ->
                                    cb.equal(
                                            root.get(
                                                    "estado"
                                            ),
                                            estado
                                    )
                    );
        }

        // =================================================
        // PACIENTE
        //
        // Si son 13 números:
        // búsqueda por DPI.
        //
        // De lo contrario:
        // búsqueda por nombre.
        // =================================================

        if (pacienteLimpio != null) {

            if (pacienteLimpio.matches(
                    "\\d{13}"
            )) {

                specification =
                        specification.and(
                                (root, query, cb) ->
                                        cb.equal(
                                                root.get(
                                                                "cita"
                                                        )
                                                        .get(
                                                                "paciente"
                                                        )
                                                        .get(
                                                                "dpi"
                                                        ),
                                                pacienteLimpio
                                        )
                        );

            } else {

                String textoPaciente =
                        pacienteLimpio
                                .toLowerCase(
                                        Locale.ROOT
                                );

                specification =
                        specification.and(
                                (root, query, cb) ->
                                        cb.like(
                                                cb.lower(
                                                        root.get(
                                                                        "cita"
                                                                )
                                                                .get(
                                                                        "paciente"
                                                                )
                                                                .get(
                                                                        "nombreCompleto"
                                                                )
                                                ),
                                                "%"
                                                        + textoPaciente
                                                        + "%"
                                        )
                        );
            }
        }

        // =================================================
        // MÉDICO
        // =================================================

        if (medicoLimpio != null) {

            String textoMedico =
                    medicoLimpio
                            .toLowerCase(
                                    Locale.ROOT
                            );

            specification =
                    specification.and(
                            (root, query, cb) ->
                                    cb.like(
                                            cb.lower(
                                                    root.get(
                                                                    "medico"
                                                            )
                                                            .get(
                                                                    "nombreCompleto"
                                                            )
                                            ),
                                            "%"
                                                    + textoMedico
                                                    + "%"
                                    )
                    );
        }

        // =================================================
        // CONSULTA
        // =================================================

        return ordenLaboratorioRepository
                .findAll(
                        specification,
                        Sort.by(
                                Sort.Direction.DESC,
                                "fechaHoraCreacion"
                        )
                );
    }

    // =====================================================
    // BUSCAR ORDEN SEGURA
    //
    // Puede visualizar:
    //
    // - PENDIENTE.
    // - EN_PROCESO.
    // - COMPLETADA.
    // - EXTERNA.
    //
    // Siempre que pertenezca a su misma sucursal.
    // =====================================================

    @Transactional(
            readOnly = true
    )
    public OrdenLaboratorio buscarOrdenSegura(
            Long idOrdenLaboratorio,
            Long idLaboratorista,
            Long idSucursal
    ) {

        validarId(
                idOrdenLaboratorio,
                "orden de laboratorio"
        );

        validarLaboratoristaAutenticado(
                idLaboratorista,
                idSucursal
        );

        return ordenLaboratorioRepository
                .findByIdOrdenLaboratorioAndCitaSucursalIdSucursal(
                        idOrdenLaboratorio,
                        idSucursal
                )
                .orElseThrow(
                        () ->
                                new IllegalStateException(
                                        "La orden de laboratorio no existe "
                                                + "o pertenece a otra sucursal."
                                )
                );
    }

    // =====================================================
    // LISTAR EXÁMENES DE LA ORDEN
    // =====================================================

    @Transactional(
            readOnly = true
    )
    public List<DetalleOrdenLaboratorio>
    listarDetallesOrden(
            Long idOrdenLaboratorio,
            Long idLaboratorista,
            Long idSucursal
    ) {

        OrdenLaboratorio orden =
                buscarOrdenSegura(
                        idOrdenLaboratorio,
                        idLaboratorista,
                        idSucursal
                );

        return detalleOrdenLaboratorioRepository
                .findByOrdenLaboratorioIdOrdenLaboratorioOrderByNombreExamenAsc(
                        orden.getIdOrdenLaboratorio()
                );
    }

    // =====================================================
    // CALCULAR TOTAL DE LA ORDEN
    //
    // Utiliza el precio histórico guardado en el detalle,
    // NO el precio actual del catálogo.
    // =====================================================

    @Transactional(
            readOnly = true
    )
    public BigDecimal calcularMontoTotal(
            Long idOrdenLaboratorio,
            Long idLaboratorista,
            Long idSucursal
    ) {

        List<DetalleOrdenLaboratorio> detalles =
                listarDetallesOrden(
                        idOrdenLaboratorio,
                        idLaboratorista,
                        idSucursal
                );

        BigDecimal total =
                BigDecimal.ZERO;

        for (
                DetalleOrdenLaboratorio detalle
                : detalles
        ) {

            if (detalle.getPrecioExamen() == null) {

                throw new IllegalStateException(
                        "Uno de los exámenes de la orden "
                                + "no tiene un monto válido."
                );
            }

            if (detalle.getPrecioExamen()
                    .compareTo(
                            BigDecimal.ZERO
                    ) < 0) {

                throw new IllegalStateException(
                        "Uno de los exámenes contiene "
                                + "un monto inválido."
                );
            }

            total =
                    total.add(
                            detalle.getPrecioExamen()
                    );
        }

        return total;
    }

    // =====================================================
    // CU-09
    // VALIDAR ORDEN PARA TOMA DE MUESTRAS
    //
    // No registra el pago.
    //
    // Únicamente verifica que CU-16 ya haya realizado
    // posteriormente la transición a EN_PROCESO.
    // =====================================================

    @Transactional(
            readOnly = true
    )
    public OrdenLaboratorio validarOrdenParaTomaMuestras(
            Long idOrdenLaboratorio,
            Long idLaboratorista,
            Long idSucursal
    ) {

        OrdenLaboratorio orden =
                buscarOrdenSegura(
                        idOrdenLaboratorio,
                        idLaboratorista,
                        idSucursal
                );

        // =================================================
        // ORDEN EXTERNA
        // =================================================

        if (orden.isOrdenExterna()) {

            throw new IllegalStateException(
                    "La orden corresponde a un laboratorio externo "
                            + "y no debe procesarse dentro del hospital."
            );
        }

        // =================================================
        // PAGO PENDIENTE
        // =================================================

        if (orden.estaPendiente()) {

            throw new IllegalStateException(
                    MENSAJE_PAGO_PENDIENTE
            );
        }

        // =================================================
        // CANCELADA
        // =================================================

        if (orden.estaCancelada()) {

            throw new IllegalStateException(
                    "La orden de laboratorio se encuentra cancelada."
            );
        }

        // =================================================
        // COMPLETADA
        // =================================================

        if (orden.estaCompletada()) {

            throw new IllegalStateException(
                    "La orden de laboratorio ya se encuentra completada."
            );
        }

        // =================================================
        // DEBE ESTAR EN PROCESO
        // =================================================

        if (!orden.estaEnProceso()) {

            throw new IllegalStateException(
                    "La orden debe encontrarse en estado "
                            + "En Proceso antes de proceder "
                            + "con la toma de muestras."
            );
        }

        return orden;
    }

    // =====================================================
    // VALIDAR ORDEN PARA REGISTRAR RESULTADOS
    //
    // El mismo requisito aplica:
    //
    // pago completado → EN_PROCESO
    // =====================================================

    @Transactional(
            readOnly = true
    )
    public OrdenLaboratorio validarOrdenParaResultados(
            Long idOrdenLaboratorio,
            Long idLaboratorista,
            Long idSucursal
    ) {

        return validarOrdenParaTomaMuestras(
                idOrdenLaboratorio,
                idLaboratorista,
                idSucursal
        );
    }

    // =====================================================
    // BUSCAR DETALLE SEGURO PARA RESULTADO
    //
    // Protege contra manipulación de:
    //
    // - idDetalle.
    // - idOrden.
    // - sucursal.
    // =====================================================

    @Transactional(
            readOnly = true
    )
    public DetalleOrdenLaboratorio
    buscarDetalleParaResultado(
            Long idDetalleOrdenLaboratorio,
            Long idOrdenLaboratorio,
            Long idLaboratorista,
            Long idSucursal
    ) {

        validarId(
                idDetalleOrdenLaboratorio,
                "detalle del examen"
        );

        validarId(
                idOrdenLaboratorio,
                "orden de laboratorio"
        );

        /*
         * Verifica laboratorista, sucursal, estado,
         * pago y que no sea una orden externa.
         */
        validarOrdenParaResultados(
                idOrdenLaboratorio,
                idLaboratorista,
                idSucursal
        );

        return detalleOrdenLaboratorioRepository
                .findByIdDetalleOrdenLaboratorioAndOrdenLaboratorioIdOrdenLaboratorioAndOrdenLaboratorioCitaSucursalIdSucursal(
                        idDetalleOrdenLaboratorio,
                        idOrdenLaboratorio,
                        idSucursal
                )
                .orElseThrow(
                        () ->
                                new IllegalStateException(
                                        "El examen seleccionado no pertenece "
                                                + "a la orden o corresponde "
                                                + "a otra sucursal."
                                )
                );
    }

    // =====================================================
    // RN-GLOBAL-001
    // VALIDAR DPI
    // =====================================================

    private void validarDpi(
            String dpi
    ) {

        if (dpi == null
                || dpi.isBlank()) {

            throw new IllegalArgumentException(
                    "El campo DPI es obligatorio. "
                            + "Por favor, ingrese su número de DPI."
            );
        }

        String valor =
                dpi.trim();

        if (!valor.matches(
                "\\d+"
        )) {

            throw new IllegalArgumentException(
                    "El DPI debe contener únicamente números. "
                            + "No se permiten letras ni caracteres especiales."
            );
        }

        if (valor.length() != 13) {

            throw new IllegalArgumentException(
                    "El DPI debe contener exactamente 13 dígitos. "
                            + "Usted ingresó "
                            + valor.length()
                            + " dígitos."
            );
        }
    }

    // =====================================================
    // LIMPIAR FILTRO
    // =====================================================

    private String limpiarFiltro(
            String valor
    ) {

        if (valor == null
                || valor.isBlank()) {

            return null;
        }

        return valor.trim();
    }

    // =====================================================
    // VALIDAR ID
    // =====================================================

    private void validarId(
            Long id,
            String nombre
    ) {

        if (id == null
                || id <= 0) {

            throw new IllegalArgumentException(
                    "El identificador de "
                            + nombre
                            + " no es válido."
            );
        }
    }
}