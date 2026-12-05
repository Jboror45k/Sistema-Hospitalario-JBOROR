package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.model.DetalleOrdenLaboratorio;
import com.hospital.sistemahospitalario.model.OrdenLaboratorio;
import com.hospital.sistemahospitalario.model.ResultadoLaboratorio;
import com.hospital.sistemahospitalario.model.Usuario;

import com.hospital.sistemahospitalario.repository.DetalleOrdenLaboratorioRepository;
import com.hospital.sistemahospitalario.repository.OrdenLaboratorioRepository;
import com.hospital.sistemahospitalario.repository.ResultadoLaboratorioRepository;
import com.hospital.sistemahospitalario.repository.UsuarioRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

@Service
public class ResultadoLaboratorioService {

    private static final String MODULO_AUDITORIA =
            "LABORATORIO";

    private static final String ROL_ADMINISTRADOR =
            "Administrador";


    // =====================================================
    // DEPENDENCIAS
    // =====================================================

    private final LaboratorioService
            laboratorioService;

    private final OrdenLaboratorioService
            ordenLaboratorioService;

    private final ResultadoLaboratorioRepository
            resultadoLaboratorioRepository;

    private final DetalleOrdenLaboratorioRepository
            detalleOrdenLaboratorioRepository;

    private final OrdenLaboratorioRepository
            ordenLaboratorioRepository;

    private final UsuarioRepository
            usuarioRepository;

    private final AuditoriaService
            auditoriaService;


    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    public ResultadoLaboratorioService(
            LaboratorioService laboratorioService,
            OrdenLaboratorioService ordenLaboratorioService,
            ResultadoLaboratorioRepository resultadoLaboratorioRepository,
            DetalleOrdenLaboratorioRepository detalleOrdenLaboratorioRepository,
            OrdenLaboratorioRepository ordenLaboratorioRepository,
            UsuarioRepository usuarioRepository,
            AuditoriaService auditoriaService
    ) {

        this.laboratorioService =
                laboratorioService;

        this.ordenLaboratorioService =
                ordenLaboratorioService;

        this.resultadoLaboratorioRepository =
                resultadoLaboratorioRepository;

        this.detalleOrdenLaboratorioRepository =
                detalleOrdenLaboratorioRepository;

        this.ordenLaboratorioRepository =
                ordenLaboratorioRepository;

        this.usuarioRepository =
                usuarioRepository;

        this.auditoriaService =
                auditoriaService;
    }


    // =====================================================
    // LISTAR RESULTADOS DE UNA ORDEN
    // =====================================================

    @Transactional(readOnly = true)
    public List<ResultadoLaboratorio> listarResultadosOrden(
            Long idOrdenLaboratorio,
            Long idLaboratorista,
            Long idSucursal
    ) {

        laboratorioService
                .buscarOrdenSegura(
                        idOrdenLaboratorio,
                        idLaboratorista,
                        idSucursal
                );

        return resultadoLaboratorioRepository
                .findByDetalleOrdenLaboratorioOrdenLaboratorioIdOrdenLaboratorioOrderByDetalleOrdenLaboratorioNombreExamenAsc(
                        idOrdenLaboratorio
                );
    }


    // =====================================================
    // LISTAR RESULTADOS PUBLICADOS PARA EL MÉDICO
    // =====================================================

    @Transactional(readOnly = true)
    public List<ResultadoLaboratorio>
    listarResultadosPublicadosParaMedico(
            Long idOrdenLaboratorio,
            Long idMedico,
            Long idSucursal
    ) {

        validarId(
                idOrdenLaboratorio,
                "orden de laboratorio"
        );

        validarId(
                idMedico,
                "médico"
        );

        validarId(
                idSucursal,
                "sucursal"
        );

        OrdenLaboratorio orden =
                ordenLaboratorioService
                        .buscarOrdenDelMedico(
                                idOrdenLaboratorio,
                                idMedico,
                                idSucursal
                        );

        if (orden.isOrdenExterna()) {

            return List.of();
        }

        return resultadoLaboratorioRepository
                .findByDetalleOrdenLaboratorioOrdenLaboratorioIdOrdenLaboratorioOrderByDetalleOrdenLaboratorioNombreExamenAsc(
                        idOrdenLaboratorio
                )
                .stream()
                .filter(
                        ResultadoLaboratorio::estaPublicado
                )
                .toList();
    }


    // =====================================================
    // BUSCAR RESULTADO DE UN EXAMEN
    // =====================================================

    @Transactional(readOnly = true)
    public ResultadoLaboratorio buscarResultadoPorDetalle(
            Long idDetalleOrdenLaboratorio,
            Long idOrdenLaboratorio,
            Long idLaboratorista,
            Long idSucursal
    ) {

        DetalleOrdenLaboratorio detalle =
                laboratorioService
                        .buscarDetalleParaResultado(
                                idDetalleOrdenLaboratorio,
                                idOrdenLaboratorio,
                                idLaboratorista,
                                idSucursal
                        );

        return resultadoLaboratorioRepository
                .findByDetalleOrdenLaboratorioIdDetalleOrdenLaboratorio(
                        detalle.getIdDetalleOrdenLaboratorio()
                )
                .orElse(null);
    }


    // =====================================================
    // GUARDAR / ACTUALIZAR / CORREGIR RESULTADO
    // =====================================================

    @Transactional
    public ResultadoLaboratorio guardarResultado(
            Long idOrdenLaboratorio,
            Long idDetalleOrdenLaboratorio,
            Long idLaboratorista,
            Long idSucursal,
            String valorResultado,
            String unidadResultado,
            LocalDate fechaResultado,
            boolean fueraRango,
            String observacionesResultado
    ) {

        // =================================================
        // LABORATORISTA
        // =================================================

        Usuario laboratorista =
                laboratorioService
                        .validarLaboratoristaAutenticado(
                                idLaboratorista,
                                idSucursal
                        );


        // =================================================
        // DETALLE SEGURO
        //
        // Comprueba:
        //
        // - sucursal;
        // - orden interna;
        // - orden EN_PROCESO;
        // - detalle perteneciente a la orden.
        // =================================================

        DetalleOrdenLaboratorio detalle =
                laboratorioService
                        .buscarDetalleParaResultado(
                                idDetalleOrdenLaboratorio,
                                idOrdenLaboratorio,
                                idLaboratorista,
                                idSucursal
                        );


        // =================================================
        // LIMPIAR DATOS
        // =================================================

        String valorLimpio =
                limpiarTextoObligatorio(
                        valorResultado,
                        "El valor del resultado es obligatorio."
                );

        String unidadLimpia =
                limpiarTextoOpcional(
                        unidadResultado
                );

        String observacionesLimpias =
                limpiarTextoOpcional(
                        observacionesResultado
                );


        // =================================================
        // VALIDACIONES
        // =================================================

        if (valorLimpio.length() > 500) {

            throw new IllegalStateException(
                    "El valor del resultado no puede superar "
                            + "los 500 caracteres."
            );
        }

        if (unidadLimpia != null
                &&
                unidadLimpia.length() > 50) {

            throw new IllegalStateException(
                    "La unidad del resultado no puede superar "
                            + "los 50 caracteres."
            );
        }

        if (observacionesLimpias != null
                &&
                observacionesLimpias.length() > 5000) {

            throw new IllegalStateException(
                    "Las observaciones del resultado no pueden "
                            + "superar los 5000 caracteres."
            );
        }

        if (fechaResultado == null) {

            throw new IllegalStateException(
                    "La fecha del resultado es obligatoria."
            );
        }


        // =================================================
        // BUSCAR RESULTADO EXISTENTE
        // =================================================

        ResultadoLaboratorio resultado =
                resultadoLaboratorioRepository
                        .findByDetalleOrdenLaboratorioIdDetalleOrdenLaboratorio(
                                detalle.getIdDetalleOrdenLaboratorio()
                        )
                        .orElse(null);

        boolean nuevo =
                resultado == null;


        // =================================================
        // DATOS ANTERIORES
        //
        // Se utilizan para comprobar que una corrección
        // autorizada realmente modifica el resultado.
        // =================================================

        boolean correccionAutorizada =
                resultado != null
                        &&
                        resultado.estaCorreccionAutorizada();

        String valorAnterior =
                resultado != null
                        ? resultado.getValorResultado()
                        : null;

        String unidadAnterior =
                resultado != null
                        ? resultado.getUnidadResultado()
                        : null;

        LocalDate fechaAnterior =
                resultado != null
                        ? resultado.getFechaResultado()
                        : null;

        boolean fueraRangoAnterior =
                resultado != null
                        &&
                        resultado.isFueraRango();

        String observacionesAnteriores =
                resultado != null
                        ? resultado.getObservacionesResultado()
                        : null;


        // =================================================
        // CREAR O ACTUALIZAR
        // =================================================

        if (nuevo) {

            resultado =
                    new ResultadoLaboratorio(
                            detalle,
                            laboratorista
                    );

        } else {

            // =============================================
            // PUBLICADO SIN AUTORIZACIÓN = NO EDITABLE
            // =============================================

            if (resultado.estaPublicado()) {

                throw new IllegalStateException(
                        "El resultado ya fue publicado y no puede "
                                + "ser modificado sin autorización."
                );
            }


            // =============================================
            // INVALIDAR VALIDACIÓN SI SE MODIFICA
            // =============================================

            if (resultado.estaValidado()) {

                resultado.quitarValidacion();
            }
        }


        // =================================================
        // UNIDAD POR DEFECTO
        // =================================================

        if (unidadLimpia == null) {

            unidadLimpia =
                    limpiarTextoOpcional(
                            detalle.getUnidadMedida()
                    );
        }


        // =================================================
        // ASIGNAR DATOS
        // =================================================

        resultado.setValorResultado(
                valorLimpio
        );

        resultado.setUnidadResultado(
                unidadLimpia
        );

        resultado.setFechaResultado(
                fechaResultado
        );

        resultado.setFueraRango(
                fueraRango
        );

        resultado.setObservacionesResultado(
                observacionesLimpias
        );


        // =================================================
        // CORRECCIÓN AUTORIZADA
        //
        // No basta con volver a guardar.
        // Debe existir al menos un cambio real.
        // =================================================

        if (correccionAutorizada) {

            boolean huboCambio =
                    !Objects.equals(
                            valorAnterior,
                            valorLimpio
                    )
                            ||
                            !Objects.equals(
                                    unidadAnterior,
                                    unidadLimpia
                            )
                            ||
                            !Objects.equals(
                                    fechaAnterior,
                                    fechaResultado
                            )
                            ||
                            fueraRangoAnterior != fueraRango
                            ||
                            !Objects.equals(
                                    observacionesAnteriores,
                                    observacionesLimpias
                            );

            if (!huboCambio) {

                throw new IllegalStateException(
                        "Debe realizar al menos una modificación "
                                + "antes de guardar la corrección."
                );
            }

            /*
             * Una vez comprobado que hubo una modificación,
             * consumimos la autorización pendiente.
             *
             * Desde este momento el resultado puede volver
             * a entrar al proceso normal de validación.
             */
            resultado.marcarCorreccionAplicada();
        }


        // =================================================
        // VALIDAR ENTIDAD
        // =================================================

        resultado.validar();


        // =================================================
        // GUARDAR
        // =================================================

        resultado =
                resultadoLaboratorioRepository
                        .saveAndFlush(
                                resultado
                        );


        // =================================================
        // AUDITORÍA
        // =================================================

        if (nuevo) {

            registrarAuditoria(
                    laboratorista,
                    "RESULTADO_LABORATORIO_CREADO",
                    resultado,
                    "Se registró el resultado del examen "
            );

        } else if (correccionAutorizada) {

            registrarAuditoria(
                    laboratorista,
                    "RESULTADO_LABORATORIO_CORREGIDO",
                    resultado,
                    "Se aplicó la corrección autorizada al examen "
            );

        } else {

            registrarAuditoria(
                    laboratorista,
                    "RESULTADO_LABORATORIO_ACTUALIZADO",
                    resultado,
                    "Se actualizó el resultado del examen "
            );
        }

        return resultado;
    }


    // =====================================================
    // LISTAR PENDIENTES DE VALIDACIÓN
    // =====================================================

    @Transactional(readOnly = true)
    public List<ResultadoLaboratorio> listarPendientesValidacion(
            Long idSupervisor,
            Long idSucursal
    ) {

        validarSupervisor(
                idSupervisor,
                idSucursal
        );

        /*
         * El Repository devuelve resultados:
         *
         * - no publicados;
         * - no validados;
         * - EN_PROCESO.
         *
         * Aquí excluimos los que tienen una corrección
         * autorizada todavía pendiente de ser aplicada.
         *
         * Cuando Laboratorio aplique la corrección,
         * correccionAutorizada volverá a false y entonces
         * sí aparecerá para validación.
         */
        return resultadoLaboratorioRepository
                .listarPendientesValidacionPorSucursal(
                        idSucursal,
                        OrdenLaboratorio
                                .EstadoOrdenLaboratorio
                                .EN_PROCESO
                )
                .stream()
                .filter(
                        resultado ->
                                !resultado
                                        .estaCorreccionAutorizada()
                )
                .toList();
    }


    // =====================================================
    // LISTAR RESULTADOS PUBLICADOS PARA SUPERVISIÓN
    // =====================================================

    @Transactional(readOnly = true)
    public List<ResultadoLaboratorio>
    listarPublicadosParaSupervisor(
            Long idSupervisor,
            Long idSucursal
    ) {

        validarSupervisor(
                idSupervisor,
                idSucursal
        );

        return resultadoLaboratorioRepository
                .listarPublicadosPorSucursal(
                        idSucursal,
                        OrdenLaboratorio
                                .EstadoOrdenLaboratorio
                                .EN_PROCESO,
                        OrdenLaboratorio
                                .EstadoOrdenLaboratorio
                                .COMPLETADA
                );
    }


    // =====================================================
    // VALIDAR RESULTADO POR SUPERVISOR
    // =====================================================

    @Transactional
    public ResultadoLaboratorio validarPorSupervisor(
            Long idResultadoLaboratorio,
            Long idSupervisor,
            Long idSucursal
    ) {

        // =================================================
        // ADMINISTRADOR
        // =================================================

        Usuario supervisor =
                validarSupervisor(
                        idSupervisor,
                        idSucursal
                );


        // =================================================
        // RESULTADO
        // =================================================

        ResultadoLaboratorio resultado =
                buscarResultadoParaSupervisor(
                        idResultadoLaboratorio,
                        idSucursal
                );


        // =================================================
        // PUBLICADO
        // =================================================

        if (resultado.estaPublicado()) {

            throw new IllegalStateException(
                    "El resultado ya se encuentra publicado."
            );
        }


        // =================================================
        // CORRECCIÓN TODAVÍA PENDIENTE
        // =================================================

        if (resultado.estaCorreccionAutorizada()) {

            throw new IllegalStateException(
                    "La corrección ya fue autorizada, pero el personal "
                            + "de Laboratorio todavía debe registrar "
                            + "la corrección antes de una nueva validación."
            );
        }


        // =================================================
        // NO PERMITIR AUTOAPROBACIÓN
        // =================================================

        if (resultado.getUsuarioRegistro() != null
                &&
                resultado.getUsuarioRegistro()
                        .getIdUsuario() != null
                &&
                Objects.equals(
                        resultado.getUsuarioRegistro()
                                .getIdUsuario(),
                        supervisor.getIdUsuario()
                )) {

            throw new IllegalStateException(
                    "El usuario que registró el resultado "
                            + "no puede validar su propio resultado."
            );
        }


        // =================================================
        // VALIDAR
        // =================================================

        resultado.validarResultado(
                supervisor
        );

        resultado =
                resultadoLaboratorioRepository
                        .saveAndFlush(
                                resultado
                        );


        // =================================================
        // AUDITORÍA
        // =================================================

        registrarAuditoria(
                supervisor,
                "RESULTADO_LABORATORIO_VALIDADO",
                resultado,
                "Se realizó la validación de supervisor "
                        + "para el examen "
        );

        return resultado;
    }


    // =====================================================
    // PUBLICAR RESULTADO
    // =====================================================

    @Transactional
    public ResultadoLaboratorio publicarResultado(
            Long idResultadoLaboratorio,
            Long idLaboratorista,
            Long idSucursal
    ) {

        // =================================================
        // LABORATORISTA
        // =================================================

        Usuario laboratorista =
                laboratorioService
                        .validarLaboratoristaAutenticado(
                                idLaboratorista,
                                idSucursal
                        );


        // =================================================
        // RESULTADO
        // =================================================

        ResultadoLaboratorio resultado =
                buscarResultadoParaLaboratorista(
                        idResultadoLaboratorio,
                        idLaboratorista,
                        idSucursal
                );


        // =================================================
        // CORRECCIÓN PENDIENTE
        // =================================================

        if (resultado.estaCorreccionAutorizada()) {

            throw new IllegalStateException(
                    "La corrección autorizada todavía debe ser "
                            + "aplicada antes de publicar el resultado."
            );
        }


        // =================================================
        // VALIDACIÓN DE SUPERVISOR
        // =================================================

        if (!resultado.estaValidado()) {

            throw new IllegalStateException(
                    "El resultado debe contar con validación "
                            + "de supervisor antes de publicarse."
            );
        }


        // =================================================
        // PUBLICAR
        // =================================================

        resultado.publicar();

        resultado =
                resultadoLaboratorioRepository
                        .saveAndFlush(
                                resultado
                        );


        // =================================================
        // AUDITORÍA
        // =================================================

        registrarAuditoria(
                laboratorista,
                "RESULTADO_LABORATORIO_PUBLICADO",
                resultado,
                "Se publicó el resultado del examen "
        );


        // =================================================
        // COMPLETAR ORDEN
        // =================================================

        completarOrdenSiCorresponde(
                resultado.getDetalleOrdenLaboratorio()
                        .getOrdenLaboratorio(),
                laboratorista
        );

        return resultado;
    }


    // =====================================================
    // AUTORIZAR CORRECCIÓN DE RESULTADO PUBLICADO
    // =====================================================

    @Transactional
    public ResultadoLaboratorio
    autorizarCorreccionResultadoPublicado(
            Long idResultadoLaboratorio,
            Long idAdministrador,
            Long idSucursal,
            String motivo
    ) {

        validarId(
                idResultadoLaboratorio,
                "resultado de laboratorio"
        );

        validarId(
                idAdministrador,
                "administrador"
        );

        validarId(
                idSucursal,
                "sucursal"
        );


        // =================================================
        // ADMINISTRADOR
        // =================================================

        Usuario administrador =
                validarSupervisor(
                        idAdministrador,
                        idSucursal
                );


        // =================================================
        // MOTIVO
        // =================================================

        String motivoLimpio =
                limpiarTextoObligatorio(
                        motivo,
                        "Debe indicar el motivo de la corrección."
                );

        if (motivoLimpio.length() > 1000) {

            throw new IllegalArgumentException(
                    "El motivo de la corrección no puede superar "
                            + "los 1000 caracteres."
            );
        }


        // =================================================
        // RESULTADO PUBLICADO
        // =================================================

        ResultadoLaboratorio resultado =
                buscarResultadoPublicadoParaCorreccion(
                        idResultadoLaboratorio,
                        idSucursal
                );


        // =================================================
        // ORDEN
        // =================================================

        OrdenLaboratorio orden =
                resultado
                        .getDetalleOrdenLaboratorio()
                        .getOrdenLaboratorio();


        // =================================================
        // AUTORIZAR
        // =================================================

        resultado.autorizarCorreccionPublicada(
                administrador,
                motivoLimpio
        );


        // =================================================
        // REABRIR ORDEN
        //
        // Si todos los resultados estaban publicados,
        // la orden estaba COMPLETADA.
        //
        // Para permitir trabajar nuevamente el resultado
        // debe regresar a EN_PROCESO.
        // =================================================

        if (orden.estaCompletada()) {

            orden.setEstado(
                    OrdenLaboratorio
                            .EstadoOrdenLaboratorio
                            .EN_PROCESO
            );

            ordenLaboratorioRepository
                    .saveAndFlush(
                            orden
                    );
        }


        // =================================================
        // GUARDAR RESULTADO
        // =================================================

        resultado =
                resultadoLaboratorioRepository
                        .saveAndFlush(
                                resultado
                        );


        // =================================================
        // AUDITORÍA
        // =================================================

        registrarAuditoria(
                administrador,
                "CORRECCION_RESULTADO_AUTORIZADA",
                resultado,
                "Se autorizó la corrección del examen "
        );

        return resultado;
    }


    // =====================================================
    // BUSCAR RESULTADO PUBLICADO PARA CORRECCIÓN
    // =====================================================

    @Transactional(readOnly = true)
    public ResultadoLaboratorio
    buscarResultadoPublicadoParaCorreccion(
            Long idResultadoLaboratorio,
            Long idSucursal
    ) {

        validarId(
                idResultadoLaboratorio,
                "resultado de laboratorio"
        );

        validarId(
                idSucursal,
                "sucursal"
        );


        ResultadoLaboratorio resultado =
                resultadoLaboratorioRepository
                        .findByIdResultadoLaboratorio(
                                idResultadoLaboratorio
                        )
                        .orElseThrow(
                                () ->
                                        new IllegalStateException(
                                                "El resultado de laboratorio "
                                                        + "no existe."
                                        )
                        );


        // =================================================
        // ESTRUCTURA
        // =================================================

        if (resultado.getDetalleOrdenLaboratorio() == null
                ||
                resultado.getDetalleOrdenLaboratorio()
                        .getOrdenLaboratorio() == null
                ||
                resultado.getDetalleOrdenLaboratorio()
                        .getOrdenLaboratorio()
                        .getCita() == null
                ||
                resultado.getDetalleOrdenLaboratorio()
                        .getOrdenLaboratorio()
                        .getCita()
                        .getSucursal() == null
                ||
                resultado.getDetalleOrdenLaboratorio()
                        .getOrdenLaboratorio()
                        .getCita()
                        .getSucursal()
                        .getIdSucursal() == null) {

            throw new IllegalStateException(
                    "El resultado no contiene información "
                            + "válida de sucursal."
            );
        }


        OrdenLaboratorio orden =
                resultado
                        .getDetalleOrdenLaboratorio()
                        .getOrdenLaboratorio();


        // =================================================
        // SUCURSAL
        // =================================================

        Long idSucursalOrden =
                orden
                        .getCita()
                        .getSucursal()
                        .getIdSucursal();

        if (!Objects.equals(
                idSucursal,
                idSucursalOrden
        )) {

            throw new IllegalStateException(
                    "El resultado pertenece a otra sucursal."
            );
        }


        // =================================================
        // ORDEN EXTERNA
        // =================================================

        if (orden.isOrdenExterna()) {

            throw new IllegalStateException(
                    "Las órdenes externas no generan "
                            + "resultados internos."
            );
        }


        // =================================================
        // ESTADO
        // =================================================

        if (!orden.estaEnProceso()
                &&
                !orden.estaCompletada()) {

            throw new IllegalStateException(
                    "Solo puede autorizarse la corrección "
                            + "de resultados pertenecientes a órdenes "
                            + "En Proceso o Completadas."
            );
        }


        // =================================================
        // DEBE ESTAR PUBLICADO
        // =================================================

        if (!resultado.estaPublicado()) {

            throw new IllegalStateException(
                    "Solamente puede autorizarse la corrección "
                            + "de un resultado publicado."
            );
        }

        return resultado;
    }


    // =====================================================
    // BUSCAR RESULTADO SEGURO PARA LABORATORISTA
    // =====================================================

    @Transactional(readOnly = true)
    public ResultadoLaboratorio
    buscarResultadoParaLaboratorista(
            Long idResultadoLaboratorio,
            Long idLaboratorista,
            Long idSucursal
    ) {

        validarId(
                idResultadoLaboratorio,
                "resultado de laboratorio"
        );


        ResultadoLaboratorio resultado =
                resultadoLaboratorioRepository
                        .findByIdResultadoLaboratorio(
                                idResultadoLaboratorio
                        )
                        .orElseThrow(
                                () ->
                                        new IllegalStateException(
                                                "El resultado de laboratorio "
                                                        + "no existe."
                                        )
                        );


        if (resultado.getDetalleOrdenLaboratorio() == null
                ||
                resultado.getDetalleOrdenLaboratorio()
                        .getOrdenLaboratorio() == null
                ||
                resultado.getDetalleOrdenLaboratorio()
                        .getOrdenLaboratorio()
                        .getIdOrdenLaboratorio() == null) {

            throw new IllegalStateException(
                    "El resultado no se encuentra asociado "
                            + "a una orden válida."
            );
        }


        Long idOrden =
                resultado
                        .getDetalleOrdenLaboratorio()
                        .getOrdenLaboratorio()
                        .getIdOrdenLaboratorio();


        /*
         * Comprueba nuevamente:
         *
         * - laboratorista válido;
         * - sucursal;
         * - orden interna;
         * - orden EN_PROCESO.
         */
        laboratorioService
                .validarOrdenParaResultados(
                        idOrden,
                        idLaboratorista,
                        idSucursal
                );

        return resultado;
    }


    // =====================================================
    // BUSCAR RESULTADO PARA SUPERVISIÓN
    // =====================================================

    @Transactional(readOnly = true)
    public ResultadoLaboratorio
    buscarResultadoParaSupervisor(
            Long idResultadoLaboratorio,
            Long idSucursal
    ) {

        validarId(
                idResultadoLaboratorio,
                "resultado de laboratorio"
        );

        validarId(
                idSucursal,
                "sucursal"
        );


        ResultadoLaboratorio resultado =
                resultadoLaboratorioRepository
                        .findByIdResultadoLaboratorio(
                                idResultadoLaboratorio
                        )
                        .orElseThrow(
                                () ->
                                        new IllegalStateException(
                                                "El resultado de laboratorio "
                                                        + "no existe."
                                        )
                        );


        // =================================================
        // ESTRUCTURA
        // =================================================

        if (resultado.getDetalleOrdenLaboratorio() == null
                ||
                resultado.getDetalleOrdenLaboratorio()
                        .getOrdenLaboratorio() == null
                ||
                resultado.getDetalleOrdenLaboratorio()
                        .getOrdenLaboratorio()
                        .getCita() == null
                ||
                resultado.getDetalleOrdenLaboratorio()
                        .getOrdenLaboratorio()
                        .getCita()
                        .getSucursal() == null
                ||
                resultado.getDetalleOrdenLaboratorio()
                        .getOrdenLaboratorio()
                        .getCita()
                        .getSucursal()
                        .getIdSucursal() == null) {

            throw new IllegalStateException(
                    "El resultado no contiene información "
                            + "válida de sucursal."
            );
        }


        Long idSucursalOrden =
                resultado
                        .getDetalleOrdenLaboratorio()
                        .getOrdenLaboratorio()
                        .getCita()
                        .getSucursal()
                        .getIdSucursal();


        // =================================================
        // SUCURSAL
        // =================================================

        if (!Objects.equals(
                idSucursal,
                idSucursalOrden
        )) {

            throw new IllegalStateException(
                    "El resultado pertenece a otra sucursal."
            );
        }


        OrdenLaboratorio orden =
                resultado
                        .getDetalleOrdenLaboratorio()
                        .getOrdenLaboratorio();


        // =================================================
        // ORDEN EXTERNA
        // =================================================

        if (orden.isOrdenExterna()) {

            throw new IllegalStateException(
                    "Las órdenes externas no generan "
                            + "resultados internos."
            );
        }


        // =================================================
        // ESTADO
        // =================================================

        if (!orden.estaEnProceso()) {

            throw new IllegalStateException(
                    "Solo pueden validarse resultados de "
                            + "órdenes que se encuentren En Proceso."
            );
        }

        return resultado;
    }


    // =====================================================
    // VALIDAR ADMINISTRADOR / SUPERVISOR
    // =====================================================

    @Transactional(readOnly = true)
    public Usuario validarSupervisor(
            Long idSupervisor,
            Long idSucursal
    ) {

        validarId(
                idSupervisor,
                "supervisor"
        );

        validarId(
                idSucursal,
                "sucursal"
        );


        Usuario supervisor =
                usuarioRepository
                        .findById(
                                idSupervisor
                        )
                        .orElseThrow(
                                () ->
                                        new IllegalStateException(
                                                "El usuario supervisor "
                                                        + "no existe."
                                        )
                        );


        // =================================================
        // ACTIVO
        // =================================================

        if (!Boolean.TRUE.equals(
                supervisor.getEstado()
        )) {

            throw new IllegalStateException(
                    "El usuario supervisor se encuentra inactivo."
            );
        }


        // =================================================
        // ROL
        // =================================================

        if (supervisor.getRol() == null
                ||
                supervisor.getRol()
                        .getNombreRol() == null
                ||
                supervisor.getRol()
                        .getNombreRol()
                        .isBlank()) {

            throw new IllegalStateException(
                    "El usuario supervisor no tiene "
                            + "un rol válido."
            );
        }


        if (!ROL_ADMINISTRADOR
                .equalsIgnoreCase(
                        supervisor.getRol()
                                .getNombreRol()
                                .trim()
                )) {

            throw new IllegalStateException(
                    "La validación de supervisor requiere "
                            + "autorización de un Administrador."
            );
        }


        // =================================================
        // SUCURSAL
        // =================================================

        if (supervisor.getSucursal() == null
                ||
                supervisor.getSucursal()
                        .getIdSucursal() == null) {

            throw new IllegalStateException(
                    "El supervisor no tiene una sucursal asignada."
            );
        }


        if (!Objects.equals(
                supervisor.getSucursal()
                        .getIdSucursal(),
                idSucursal
        )) {

            throw new IllegalStateException(
                    "El supervisor debe pertenecer a la "
                            + "misma sucursal del resultado."
            );
        }

        return supervisor;
    }


    // =====================================================
    // COMPLETAR ORDEN AUTOMÁTICAMENTE
    // =====================================================

    private void completarOrdenSiCorresponde(
            OrdenLaboratorio orden,
            Usuario actor
    ) {

        if (orden == null
                ||
                orden.getIdOrdenLaboratorio() == null) {

            throw new IllegalStateException(
                    "No fue posible identificar la orden "
                            + "del resultado publicado."
            );
        }


        if (actor == null
                ||
                actor.getIdUsuario() == null
                ||
                actor.getIdUsuario() <= 0) {

            throw new IllegalStateException(
                    "No fue posible identificar al usuario "
                            + "que publicó el resultado."
            );
        }


        if (orden.isOrdenExterna()) {

            return;
        }


        if (!orden.estaEnProceso()) {

            return;
        }


        Long idOrden =
                orden.getIdOrdenLaboratorio();


        // =================================================
        // TOTAL DE EXÁMENES
        // =================================================

        long cantidadExamenes =
                detalleOrdenLaboratorioRepository
                        .countByOrdenLaboratorioIdOrdenLaboratorio(
                                idOrden
                        );


        if (cantidadExamenes <= 0) {

            throw new IllegalStateException(
                    "La orden no contiene exámenes "
                            + "de laboratorio registrados."
            );
        }


        // =================================================
        // TOTAL PUBLICADOS
        // =================================================

        long cantidadPublicados =
                resultadoLaboratorioRepository
                        .countByDetalleOrdenLaboratorioOrdenLaboratorioIdOrdenLaboratorioAndPublicadoTrue(
                                idOrden
                        );


        // =================================================
        // FALTAN RESULTADOS
        // =================================================

        if (cantidadPublicados
                < cantidadExamenes) {

            return;
        }


        // =================================================
        // INCONSISTENCIA
        // =================================================

        if (cantidadPublicados
                > cantidadExamenes) {

            throw new IllegalStateException(
                    "La cantidad de resultados publicados "
                            + "no coincide con los exámenes solicitados."
            );
        }


        // =================================================
        // COMPLETAR
        // =================================================

        orden.completar();

        ordenLaboratorioRepository
                .saveAndFlush(
                        orden
                );


        registrarAuditoriaOrdenCompletada(
                actor,
                orden
        );
    }


    // =====================================================
    // AUDITORÍA DE RESULTADO
    // =====================================================

    private void registrarAuditoria(
            Usuario actor,
            String accion,
            ResultadoLaboratorio resultado,
            String descripcionInicial
    ) {

        if (actor == null
                ||
                resultado == null
                ||
                resultado.getIdResultadoLaboratorio() == null) {

            return;
        }


        String nombreRol =
                actor.getRol() != null
                        &&
                        actor.getRol()
                                .getNombreRol() != null
                        ? actor.getRol()
                        .getNombreRol()
                        : "";


        Long idSucursal =
                actor.getSucursal() != null
                        ? actor.getSucursal()
                        .getIdSucursal()
                        : null;


        String nombreSucursal =
                actor.getSucursal() != null
                        ? actor.getSucursal()
                        .getNombreSucursal()
                        : null;


        String nombreExamen =
                resultado.getDetalleOrdenLaboratorio() != null
                        &&
                        resultado.getDetalleOrdenLaboratorio()
                                .getNombreExamen() != null
                        ? resultado.getDetalleOrdenLaboratorio()
                        .getNombreExamen()
                        : "Examen";


        String numeroOrden =
                resultado.getDetalleOrdenLaboratorio() != null
                        &&
                        resultado.getDetalleOrdenLaboratorio()
                                .getOrdenLaboratorio() != null
                        ? resultado.getDetalleOrdenLaboratorio()
                        .getOrdenLaboratorio()
                        .getNumeroOrden()
                        : "";


        auditoriaService.registrar(
                actor.getIdUsuario(),
                actor.getNombreUsuario(),
                nombreRol,
                idSucursal,
                nombreSucursal,
                MODULO_AUDITORIA,
                accion,
                "RESULTADO_LABORATORIO",
                resultado.getIdResultadoLaboratorio(),
                descripcionInicial
                        + nombreExamen
                        + " de la orden "
                        + numeroOrden
                        + "."
        );
    }


    // =====================================================
    // AUDITORÍA DE ORDEN COMPLETADA
    // =====================================================

    private void registrarAuditoriaOrdenCompletada(
            Usuario actor,
            OrdenLaboratorio orden
    ) {

        if (actor == null
                ||
                orden == null
                ||
                orden.getIdOrdenLaboratorio() == null) {

            return;
        }


        String nombreRol =
                actor.getRol() != null
                        &&
                        actor.getRol()
                                .getNombreRol() != null
                        ? actor.getRol()
                        .getNombreRol()
                        : "";


        Long idSucursal =
                actor.getSucursal() != null
                        ? actor.getSucursal()
                        .getIdSucursal()
                        : null;


        String nombreSucursal =
                actor.getSucursal() != null
                        ? actor.getSucursal()
                        .getNombreSucursal()
                        : null;


        auditoriaService.registrar(
                actor.getIdUsuario(),
                actor.getNombreUsuario(),
                nombreRol,
                idSucursal,
                nombreSucursal,
                MODULO_AUDITORIA,
                "ORDEN_LABORATORIO_COMPLETADA",
                "ORDEN_LABORATORIO",
                orden.getIdOrdenLaboratorio(),
                "La orden de laboratorio "
                        + orden.getNumeroOrden()
                        + " fue completada automáticamente "
                        + "al publicarse todos sus resultados."
        );
    }


    // =====================================================
    // LIMPIAR TEXTO OBLIGATORIO
    // =====================================================

    private String limpiarTextoObligatorio(
            String valor,
            String mensaje
    ) {

        if (valor == null
                ||
                valor.isBlank()) {

            throw new IllegalArgumentException(
                    mensaje
            );
        }

        return valor.trim();
    }


    // =====================================================
    // LIMPIAR TEXTO OPCIONAL
    // =====================================================

    private String limpiarTextoOpcional(
            String valor
    ) {

        if (valor == null
                ||
                valor.isBlank()) {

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
                ||
                id <= 0) {

            throw new IllegalArgumentException(
                    "El identificador de "
                            + nombre
                            + " no es válido."
            );
        }
    }
}