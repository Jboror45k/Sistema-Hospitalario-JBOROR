package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.model.Despacho;
import com.hospital.sistemahospitalario.model.DetalleDespacho;
import com.hospital.sistemahospitalario.model.DetalleRecetaMedica;
import com.hospital.sistemahospitalario.model.InventarioFarmacia;
import com.hospital.sistemahospitalario.model.Medicamento;
import com.hospital.sistemahospitalario.model.RecetaMedica;
import com.hospital.sistemahospitalario.model.Sucursal;
import com.hospital.sistemahospitalario.model.Usuario;
import com.hospital.sistemahospitalario.model.MovimientoInventario;
import com.hospital.sistemahospitalario.repository.MovimientoInventarioRepository;
import com.hospital.sistemahospitalario.repository.DespachoRepository;
import com.hospital.sistemahospitalario.repository.DetalleDespachoRepository;
import com.hospital.sistemahospitalario.repository.DetalleRecetaMedicaRepository;
import com.hospital.sistemahospitalario.repository.InventarioFarmaciaRepository;
import com.hospital.sistemahospitalario.repository.MedicamentoRepository;
import com.hospital.sistemahospitalario.repository.RecetaMedicaRepository;
import com.hospital.sistemahospitalario.repository.UsuarioRepository;
import jakarta.transaction.Transactional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * =========================================================
 * SERVICE: DespachoMedicamentoService
 * =========================================================
 *
 * CU-11 - Despacho de Medicamentos
 *
 * Responsabilidades principales:
 *
 * - Validar al farmacéutico contra la base de datos.
 * - Validar rol y sucursal.
 * - Buscar receta por ID.
 * - Buscar receta por número RX.
 * - Buscar receta por consulta.
 * - Validar vigencia máxima de 7 días.
 * - Validar que la receta esté pendiente.
 * - Validar que no exista un despacho previo.
 * - Consultar inventario por sucursal.
 * - Validar cantidades.
 * - Validar integridad de los detalles enviados.
 * - Evitar IDs de detalle duplicados.
 * - Permitir despacho parcial.
 * - Permitir medicamento no adquirido.
 * - Permitir sustitución con motivo obligatorio.
 * - Calcular precios y total en servidor.
 * - Descontar inventario.
 * - Registrar despacho.
 * - Cambiar receta a SURTIDA.
 * - Registrar auditoría.
 *
 * IMPORTANTE:
 *
 * Este Service NO confía en:
 *
 * - rol recibido desde HTML;
 * - sucursal recibida desde HTML;
 * - precio recibido desde HTML;
 * - nombre de medicamento recibido desde HTML;
 * - ids de detalles enviados desde HTML.
 *
 * Los datos sensibles se vuelven a consultar
 * directamente desde la base de datos.
 *
 * =========================================================
 */
@Service
public class DespachoMedicamentoService {


    // =====================================================
    // DEPENDENCIAS
    // =====================================================

    private final DespachoRepository despachoRepository;

    private final DetalleDespachoRepository detalleDespachoRepository;

    private final RecetaMedicaRepository recetaMedicaRepository;

    private final DetalleRecetaMedicaRepository detalleRecetaMedicaRepository;

    private final InventarioFarmaciaRepository inventarioFarmaciaRepository;

    private final MedicamentoRepository medicamentoRepository;

    private final MovimientoInventarioRepository movimientoInventarioRepository;

    private final UsuarioRepository usuarioRepository;

    private final AuditoriaService auditoriaService;

    private final CorreoService correoService;


    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    public DespachoMedicamentoService(
            DespachoRepository despachoRepository,
            DetalleDespachoRepository detalleDespachoRepository,
            RecetaMedicaRepository recetaMedicaRepository,
            DetalleRecetaMedicaRepository detalleRecetaMedicaRepository,
            InventarioFarmaciaRepository inventarioFarmaciaRepository,
            MovimientoInventarioRepository movimientoInventarioRepository,
            MedicamentoRepository medicamentoRepository,
            UsuarioRepository usuarioRepository,
            AuditoriaService auditoriaService,
            CorreoService correoService
    ) {

        this.despachoRepository =
                despachoRepository;

        this.detalleDespachoRepository =
                detalleDespachoRepository;

        this.recetaMedicaRepository =
                recetaMedicaRepository;

        this.detalleRecetaMedicaRepository =
                detalleRecetaMedicaRepository;

        this.inventarioFarmaciaRepository =
                inventarioFarmaciaRepository;

        this.movimientoInventarioRepository =
                movimientoInventarioRepository;

        this.medicamentoRepository =
                medicamentoRepository;

        this.usuarioRepository =
                usuarioRepository;

        this.auditoriaService =
                auditoriaService;

        this.correoService =
                correoService;
    }

    // =====================================================
// CU-11
// LISTAR RECETAS PARA FILTROS DE FARMACIA
// =====================================================

    @Transactional
    public List<RecetaMedica> listarRecetasSucursal(
            Long idFarmaceutico
    ) {

        // =============================================
        // VALIDAR FARMACÉUTICO AUTENTICADO
        // =============================================

        Usuario farmaceutico =
                validarFarmaceutico(idFarmaceutico);

        // =============================================
        // OBTENER SUCURSAL REAL
        // =============================================

        Long idSucursal =
                obtenerIdSucursal(farmaceutico);

        // =============================================
        // RECUPERAR RECETAS DE SU SUCURSAL
        // =============================================

        return recetaMedicaRepository
                .findByCitaSucursalIdSucursalOrderByFechaHoraCreacionDesc(
                        idSucursal
                );
    }

    // =====================================================
    // BUSCAR RECETA POR ID
    // =====================================================

    @Transactional
    public RecetaMedica buscarRecetaParaFarmacia(
            Long idRecetaMedica,
            Long idFarmaceutico
    ) {

        if (idRecetaMedica == null) {

            throw new IllegalStateException(
                    "Debe ingresar el identificador de la receta."
            );
        }


        Usuario farmaceutico =
                validarFarmaceutico(
                        idFarmaceutico
                );


        Long idSucursal =
                obtenerIdSucursal(
                        farmaceutico
                );


        RecetaMedica receta =
                recetaMedicaRepository
                        .findByIdRecetaMedicaAndCitaSucursalIdSucursal(
                                idRecetaMedica,
                                idSucursal
                        )
                        .orElseThrow(
                                () -> new IllegalStateException(
                                        "La receta médica no existe "
                                                + "o no pertenece a la sucursal "
                                                + "del farmacéutico."
                                )
                        );


        validarRecetaParaDespacho(
                receta
        );


        return receta;
    }


    // =====================================================
    // BUSCAR RECETA POR NÚMERO
    // =====================================================
    //
    // Ejemplo:
    //
    // RX-20260927-8EE2C224
    //
    // La búsqueda sigue limitada a la sucursal
    // del farmacéutico autenticado.
    //
    // =====================================================

    @Transactional
    public RecetaMedica buscarRecetaPorNumero(
            String numeroReceta,
            Long idFarmaceutico
    ) {

        // =================================================
        // VALIDAR CRITERIO
        // =================================================

        if (
                numeroReceta == null
                        ||
                        numeroReceta.trim().isBlank()
        ) {

            throw new IllegalStateException(
                    "Debe ingresar el número de receta."
            );
        }


        String numeroNormalizado =
                numeroReceta
                        .trim()
                        .toUpperCase();


        // =================================================
        // VALIDAR FARMACÉUTICO
        // =================================================

        Usuario farmaceutico =
                validarFarmaceutico(
                        idFarmaceutico
                );


        // =================================================
        // SUCURSAL REAL DEL FARMACÉUTICO
        // =================================================

        Long idSucursal =
                obtenerIdSucursal(
                        farmaceutico
                );


        // =================================================
        // BUSCAR RECETA EN LA MISMA SUCURSAL
        // =================================================

        RecetaMedica receta =
                recetaMedicaRepository
                        .findByNumeroRecetaAndCitaSucursalIdSucursal(
                                numeroNormalizado,
                                idSucursal
                        )
                        .orElseThrow(
                                () -> new IllegalStateException(
                                        "No existe una receta con el número "
                                                + numeroNormalizado
                                                + " en la sucursal del farmacéutico."
                                )
                        );


        // =================================================
        // VALIDAR ESTADO Y VIGENCIA
        // =================================================

        validarRecetaParaDespacho(
                receta
        );


        return receta;
    }


    // =====================================================
// CU-11
// BUSCAR RECETAS POR CONSULTA Y SUCURSAL
// =====================================================

    @Transactional
    public List<RecetaMedica> buscarRecetasPorConsulta(
            Long idConsultaMedica,
            Long idFarmaceutico
    ) {

        // =============================================
        // VALIDAR CONSULTA
        // =============================================

        if (idConsultaMedica == null || idConsultaMedica <= 0) {
            throw new IllegalStateException(
                    "Debe ingresar un ID de consulta válido."
            );
        }

        // =============================================
        // VALIDAR FARMACÉUTICO
        // =============================================

        Usuario farmaceutico =
                validarFarmaceutico(idFarmaceutico);

        Long idSucursal =
                obtenerIdSucursal(farmaceutico);

        // =============================================
        // BUSCAR TODAS LAS RECETAS DE LA CONSULTA
        // DENTRO DE LA SUCURSAL DEL FARMACÉUTICO
        // =============================================

        return recetaMedicaRepository
                .findByConsultaMedicaIdConsultaMedicaAndCitaSucursalIdSucursalOrderByFechaHoraCreacionDesc(
                        idConsultaMedica,
                        idSucursal
                );
    }


    // =====================================================
    // OBTENER DETALLES DE RECETA
    // =====================================================

    @Transactional
    public List<DetalleRecetaMedica> listarDetallesReceta(
            Long idRecetaMedica,
            Long idFarmaceutico
    ) {

        buscarRecetaParaFarmacia(
                idRecetaMedica,
                idFarmaceutico
        );


        return detalleRecetaMedicaRepository
                .findByRecetaMedicaIdRecetaMedicaOrderByIdDetalleRecetaMedicaAsc(
                        idRecetaMedica
                );
    }


    // =====================================================
    // CONSULTAR INVENTARIO DE SUCURSAL
    // =====================================================

    @Transactional
    public List<InventarioFarmacia> listarInventarioSucursal(
            Long idFarmaceutico
    ) {

        Usuario farmaceutico =
                validarFarmaceutico(
                        idFarmaceutico
                );


        Long idSucursal =
                obtenerIdSucursal(
                        farmaceutico
                );


        return inventarioFarmaciaRepository
                .findBySucursalIdSucursalAndEstadoTrueOrderByMedicamentoNombreMedicamentoAsc(
                        idSucursal
                );
    }


    // =====================================================
    // CONFIRMAR DESPACHO
    // =====================================================

    @Transactional
    public Despacho confirmarDespacho(
            Long idRecetaMedica,
            Long idFarmaceutico,

            List<Long> idsDetalleReceta,
            List<Long> idsMedicamentoEntregado,
            List<Integer> cantidadesEntregadas,
            List<Boolean> adquiridos,
            List<Boolean> sustituidos,
            List<String> motivosSustitucion,

            String observaciones
    ) {

        // =================================================
        // 1. VALIDAR FARMACÉUTICO
        // =================================================

        Usuario farmaceutico =
                validarFarmaceutico(
                        idFarmaceutico
                );


        Long idSucursal =
                obtenerIdSucursal(
                        farmaceutico
                );


        // =================================================
        // 2. BUSCAR RECETA
        // =================================================

        RecetaMedica receta =
                recetaMedicaRepository
                        .findByIdRecetaMedicaAndCitaSucursalIdSucursal(
                                idRecetaMedica,
                                idSucursal
                        )
                        .orElseThrow(
                                () -> new IllegalStateException(
                                        "La receta no existe "
                                                + "o pertenece a otra sucursal."
                                )
                        );


        // =================================================
        // 3. VALIDAR RECETA
        // =================================================

        validarRecetaParaDespacho(
                receta
        );


        // =================================================
        // 4. EVITAR DOBLE DESPACHO
        // =================================================

        if (
                despachoRepository
                        .existsByRecetaMedicaIdRecetaMedica(
                                idRecetaMedica
                        )
        ) {

            throw new IllegalStateException(
                    "La receta ya posee un despacho registrado."
            );
        }


        // =================================================
        // 5. VALIDAR LISTAS
        // =================================================

        validarListasDespacho(
                idsDetalleReceta,
                idsMedicamentoEntregado,
                cantidadesEntregadas,
                adquiridos,
                sustituidos,
                motivosSustitucion
        );


        // =================================================
        // 6. OBTENER DETALLES ORIGINALES
        // =================================================

        List<DetalleRecetaMedica> detallesReceta =
                detalleRecetaMedicaRepository
                        .findByRecetaMedicaIdRecetaMedicaOrderByIdDetalleRecetaMedicaAsc(
                                idRecetaMedica
                        );


        if (
                detallesReceta == null
                        ||
                        detallesReceta.isEmpty()
        ) {

            throw new IllegalStateException(
                    "La receta no contiene medicamentos."
            );
        }


        // =================================================
        // 7. VALIDAR DETALLES ENVIADOS
        // =================================================
        //
        // No basta con validar únicamente la cantidad.
        //
        // Debemos comprobar que los identificadores enviados
        // correspondan EXACTAMENTE a los detalles de la receta.
        //
        // Esto evita:
        //
        // - IDs repetidos;
        // - omitir un medicamento;
        // - sustituir un ID por otro;
        // - enviar un detalle de otra receta.
        //
        // =================================================

        validarDetallesRecetaEnviados(
                idsDetalleReceta,
                detallesReceta
        );


        // =================================================
        // 8. CREAR CABECERA
        // =================================================

        Despacho despacho =
                new Despacho();


        despacho.setRecetaMedica(
                receta
        );


        despacho.setFarmaceutico(
                farmaceutico
        );


        despacho.setSucursal(
                farmaceutico.getSucursal()
        );


        despacho.setEstado(
                Despacho.EstadoDespacho.PENDIENTE
        );


        despacho.setObservaciones(
                observaciones
        );


        despacho.setTotal(
                BigDecimal.ZERO
        );


        Despacho despachoGuardado =
                despachoRepository.save(
                        despacho
                );


        // =================================================
        // 9. CREAR DETALLES
        // =================================================

        List<DetalleDespacho> detallesDespacho =
                new ArrayList<>();


        BigDecimal total =
                BigDecimal.ZERO;


        for (
                int i = 0;
                i < idsDetalleReceta.size();
                i++
        ) {

            Long idDetalleReceta =
                    idsDetalleReceta.get(i);


            Long idMedicamentoEntregado =
                    idsMedicamentoEntregado.get(i);


            Integer cantidadEntregada =
                    cantidadesEntregadas.get(i);


            Boolean adquirido =
                    adquiridos.get(i);


            Boolean sustituido =
                    sustituidos.get(i);


            String motivoSustitucion =
                    motivosSustitucion.get(i);


            // =============================================
            // DETALLE ORIGINAL
            // =============================================

            DetalleRecetaMedica detalleReceta =
                    buscarDetalleReceta(
                            detallesReceta,
                            idDetalleReceta
                    );


            // =============================================
            // CANTIDAD PRESCRITA
            // =============================================

            Integer cantidadPrescrita =
                    detalleReceta.getCantidad();


            if (
                    cantidadPrescrita == null
                            ||
                            cantidadPrescrita <= 0
            ) {

                throw new IllegalStateException(
                        "El medicamento "
                                + detalleReceta.getMedicamento()
                                + " no tiene una cantidad válida "
                                + "para despacho."
                );
            }


            // =============================================
            // ADQUIRIDO
            // =============================================

            if (adquirido == null) {

                throw new IllegalStateException(
                        "Debe indicar si el medicamento "
                                + detalleReceta.getMedicamento()
                                + " fue adquirido."
                );
            }


            // =============================================
            // NO ADQUIRIDO
            // =============================================

            if (
                    Boolean.FALSE.equals(
                            adquirido
                    )
            ) {

                if (
                        cantidadEntregada == null
                                ||
                                cantidadEntregada != 0
                ) {

                    throw new IllegalStateException(
                            "Cuando un medicamento no es adquirido, "
                                    + "la cantidad entregada debe ser cero."
                    );
                }


                if (
                        Boolean.TRUE.equals(
                                sustituido
                        )
                ) {

                    throw new IllegalStateException(
                            "Un medicamento no adquirido "
                                    + "no puede registrarse como sustituido."
                    );
                }


                Medicamento medicamentoOriginal =
                        obtenerMedicamentoOriginal(
                                detalleReceta
                        );


                DetalleDespacho detalleDespacho =
                        new DetalleDespacho();


                detalleDespacho.setDespacho(
                        despachoGuardado
                );


                detalleDespacho.setDetalleRecetaMedica(
                        detalleReceta
                );


                detalleDespacho.setMedicamento(
                        medicamentoOriginal
                );


                detalleDespacho.setCantidadPrescrita(
                        cantidadPrescrita
                );


                detalleDespacho.setCantidadEntregada(
                        0
                );


                detalleDespacho.setPrecioUnitario(
                        medicamentoOriginal.getPrecio()
                );


                detalleDespacho.setAdquirido(
                        false
                );


                detalleDespacho.setSustituido(
                        false
                );


                detalleDespacho.setMotivoSustitucion(
                        null
                );


                detalleDespacho.validar();


                detalleDespachoRepository.save(
                        detalleDespacho
                );


                detallesDespacho.add(
                        detalleDespacho
                );


                continue;
            }


            // =============================================
            // CASO ADQUIRIDO
            // =============================================

            if (
                    cantidadEntregada == null
                            ||
                            cantidadEntregada <= 0
            ) {

                throw new IllegalStateException(
                        "La cantidad entregada debe ser "
                                + "mayor a cero."
                );
            }


            if (
                    cantidadEntregada
                            >
                            cantidadPrescrita
            ) {

                throw new IllegalStateException(
                        "No puede entregar una cantidad mayor "
                                + "a la prescrita."
                );
            }


            // =============================================
            // MEDICAMENTO ENTREGADO
            // =============================================

            if (idMedicamentoEntregado == null) {

                throw new IllegalStateException(
                        "Debe indicar el medicamento entregado."
                );
            }


            Medicamento medicamentoEntregado =
                    medicamentoRepository
                            .findByIdMedicamentoAndEstadoTrue(
                                    idMedicamentoEntregado
                            )
                            .orElseThrow(
                                    () -> new IllegalStateException(
                                            "El medicamento seleccionado "
                                                    + "no existe o está inactivo."
                                    )
                            );

            // =============================================
// MEDICAMENTO CONTROLADO
// =============================================
//
// RNF-017
//
// Mientras no exista un mecanismo formal de
// autorización adicional, ningún medicamento
// controlado puede ser despachado.
//
// Esto evita liberar inventario sin la
// autorización requerida.
//
// =============================================

            if (medicamentoEntregado.esControlado()) {

                throw new IllegalStateException(
                        "El medicamento "
                                + medicamentoEntregado.getNombreMedicamento()
                                + " es controlado y requiere una autorización "
                                + "adicional antes de poder ser despachado."
                );
            }


            Medicamento medicamentoOriginal =
                    obtenerMedicamentoOriginal(
                            detalleReceta
                    );


            // =============================================
            // SUSTITUCIÓN
            // =============================================

            boolean realmenteSustituido =
                    !medicamentoOriginal
                            .getIdMedicamento()
                            .equals(
                                    medicamentoEntregado
                                            .getIdMedicamento()
                            );


            if (
                    realmenteSustituido
                            &&
                            !Boolean.TRUE.equals(
                                    sustituido
                            )
            ) {

                throw new IllegalStateException(
                        "El medicamento entregado es diferente "
                                + "al prescrito. Debe marcarse "
                                + "como sustitución."
                );
            }


            if (
                    !realmenteSustituido
                            &&
                            Boolean.TRUE.equals(
                                    sustituido
                            )
            ) {

                throw new IllegalStateException(
                        "No puede marcar como sustitución "
                                + "el mismo medicamento prescrito."
                );
            }


            if (
                    realmenteSustituido
                            &&
                            (
                                    motivoSustitucion == null
                                            ||
                                            motivoSustitucion
                                                    .trim()
                                                    .isBlank()
                            )
            ) {

                throw new IllegalStateException(
                        "Debe registrar el motivo "
                                + "de la sustitución."
                );
            }


            // =============================================
            // INVENTARIO
            // =============================================

            InventarioFarmacia inventario =
                    inventarioFarmaciaRepository
                            .findByMedicamentoIdMedicamentoAndSucursalIdSucursalAndEstadoTrue(
                                    medicamentoEntregado
                                            .getIdMedicamento(),
                                    idSucursal
                            )
                            .orElseThrow(
                                    () -> new IllegalStateException(
                                            "No existe inventario activo "
                                                    + "para el medicamento "
                                                    + medicamentoEntregado
                                                    .getNombreMedicamento()
                                                    + " en esta sucursal."
                                    )
                            );


            // =============================================
            // STOCK
            // =============================================

            if (
                    inventario.getStockActual()
                            <
                            cantidadEntregada
            ) {

                throw new IllegalStateException(
                        "Stock insuficiente para "
                                + medicamentoEntregado
                                .getNombreMedicamento()
                                + ". Disponible: "
                                + inventario.getStockActual()
                                + ". Solicitado: "
                                + cantidadEntregada
                                + "."
                );
            }


            // =============================================
            // DETALLE
            // =============================================

            DetalleDespacho detalleDespacho =
                    new DetalleDespacho();


            detalleDespacho.setDespacho(
                    despachoGuardado
            );


            detalleDespacho.setDetalleRecetaMedica(
                    detalleReceta
            );


            detalleDespacho.setMedicamento(
                    medicamentoEntregado
            );


            detalleDespacho.setCantidadPrescrita(
                    cantidadPrescrita
            );


            detalleDespacho.setCantidadEntregada(
                    cantidadEntregada
            );


            detalleDespacho.setPrecioUnitario(
                    medicamentoEntregado.getPrecio()
            );


            detalleDespacho.setAdquirido(
                    true
            );


            detalleDespacho.setSustituido(
                    realmenteSustituido
            );


            if (realmenteSustituido) {

                detalleDespacho.setMotivoSustitucion(
                        motivoSustitucion
                );


                // =============================================
                // PROGRAMAR NOTIFICACIÓN AL MÉDICO
                // =============================================
                //
                // El correo NO se envía todavía.
                //
                // Se ejecutará únicamente después de que
                // PostgreSQL confirme correctamente la
                // transacción del despacho.
                //
                // =============================================

                programarNotificacionSustitucionDespuesDeCommit(
                        receta,
                        medicamentoOriginal,
                        medicamentoEntregado,
                        motivoSustitucion
                );

            } else {

                detalleDespacho.setMotivoSustitucion(
                        null
                );
            }


            detalleDespacho.validar();



            // =============================================
            // DESCONTAR INVENTARIO
            // =============================================

            int stockAnterior = inventario.getStockActual();

            inventario.descontarStock(
                    cantidadEntregada
            );

            inventarioFarmaciaRepository.save(
                    inventario
            );

            // =============================================
            // CU-14 - REGISTRAR SALIDA POR DESPACHO
            // =============================================
            // Se registra dentro de la misma transacción.
            // No se descuenta el stock nuevamente.
            // =============================================

            MovimientoInventario movimientoDespacho =
                    new MovimientoInventario(
                            medicamentoEntregado,
                            farmaceutico.getSucursal(),
                            null,
                            MovimientoInventario.TipoMovimiento.SALIDA_DESPACHO,
                            cantidadEntregada,
                            "Despacho de farmacia. Receta: "
                                    + receta.getNumeroReceta(),
                            farmaceutico,
                            stockAnterior,
                            inventario.getStockActual(),
                            null,
                            null
                    );

            movimientoInventarioRepository.save(
                    movimientoDespacho
            );


            // =============================================
            // GUARDAR DETALLE
            // =============================================


            detalleDespachoRepository.save(
                    detalleDespacho
            );


            detallesDespacho.add(
                    detalleDespacho
            );


            // =============================================
            // TOTAL
            // =============================================

            total =
                    total.add(
                            detalleDespacho.getSubtotal()
                    );
        }


        // =================================================
        // 10. TOTAL
        // =================================================

        despachoGuardado.setTotal(
                total
        );


        // =================================================
        // 11. CONFIRMAR
        // =================================================

        despachoGuardado.confirmar();


        despachoGuardado.validar();


        despachoRepository.save(
                despachoGuardado
        );


        // =================================================
        // 12. RECETA SURTIDA
        // =================================================

        receta.marcarSurtida();


        recetaMedicaRepository.save(
                receta
        );


        // =================================================
        // 13. AUDITORÍA
        // =================================================

        registrarAuditoriaDespacho(
                farmaceutico,
                despachoGuardado,
                detallesDespacho
        );


        return despachoGuardado;
    }


    // =====================================================
    // VALIDAR FARMACÉUTICO
    // =====================================================

    private Usuario validarFarmaceutico(
            Long idFarmaceutico
    ) {

        if (idFarmaceutico == null) {

            throw new IllegalStateException(
                    "No existe un usuario autenticado."
            );
        }


        Usuario usuario =
                usuarioRepository
                        .findByIdUsuario(
                                idFarmaceutico
                        )
                        .orElseThrow(
                                () -> new IllegalStateException(
                                        "El usuario autenticado "
                                                + "ya no existe."
                                )
                        );


        // =================================================
        // USUARIO ACTIVO
        // =================================================

        if (
                usuario.getEstado() == null
                        ||
                        !usuario.getEstado()
        ) {

            throw new IllegalStateException(
                    "El usuario autenticado está inactivo."
            );
        }


        // =================================================
        // ROL
        // =================================================

        if (
                usuario.getRol() == null
                        ||
                        usuario.getRol().getNombreRol() == null
                        ||
                        !usuario.getRol()
                                .getNombreRol()
                                .trim()
                                .equalsIgnoreCase(
                                        "Farmacéutico"
                                )
        ) {

            throw new IllegalStateException(
                    "El usuario no tiene permisos "
                            + "para realizar despachos de Farmacia."
            );
        }


        // =================================================
        // SUCURSAL
        // =================================================

        if (
                usuario.getSucursal() == null
                        ||
                        usuario.getSucursal()
                                .getIdSucursal() == null
        ) {

            throw new IllegalStateException(
                    "El farmacéutico no tiene "
                            + "una sucursal asignada."
            );
        }


        return usuario;
    }


    // =====================================================
    // OBTENER ID SUCURSAL
    // =====================================================

    private Long obtenerIdSucursal(
            Usuario usuario
    ) {

        if (
                usuario == null
                        ||
                        usuario.getSucursal() == null
                        ||
                        usuario.getSucursal()
                                .getIdSucursal() == null
        ) {

            throw new IllegalStateException(
                    "No se pudo determinar "
                            + "la sucursal del usuario."
            );
        }


        return usuario
                .getSucursal()
                .getIdSucursal();
    }


    // =====================================================
    // VALIDAR RECETA
    // =====================================================

    private void validarRecetaParaDespacho(
            RecetaMedica receta
    ) {

        if (receta == null) {

            throw new IllegalStateException(
                    "La receta médica es obligatoria."
            );
        }


        // =================================================
        // ESTADO
        // =================================================

        if (
                receta.getEstado()
                        !=
                        RecetaMedica.EstadoReceta.PENDIENTE
        ) {

            throw new IllegalStateException(
                    "La receta no está pendiente de despacho."
            );
        }


        // =================================================
        // FECHA
        // =================================================

        if (
                receta.getFechaHoraCreacion()
                        == null
        ) {

            throw new IllegalStateException(
                    "La receta no tiene una fecha válida."
            );
        }


        OffsetDateTime ahora =
                OffsetDateTime.now();


        // =================================================
        // FECHA FUTURA
        // =================================================

        if (
                receta.getFechaHoraCreacion()
                        .isAfter(
                                ahora
                        )
        ) {

            throw new IllegalStateException(
                    "La receta contiene una fecha inválida."
            );
        }


        // =================================================
        // VIGENCIA MÁXIMA DE 7 DÍAS
        // =================================================

        Duration antiguedad =
                Duration.between(
                        receta.getFechaHoraCreacion(),
                        ahora
                );


        if (
                antiguedad.compareTo(
                        Duration.ofDays(7)
                ) > 0
        ) {

            throw new IllegalStateException(
                    "La receta médica está vencida. "
                            + "La vigencia máxima es de 7 días."
            );
        }
    }


    // =====================================================
    // VALIDAR LISTAS
    // =====================================================

    private void validarListasDespacho(
            List<Long> idsDetalleReceta,
            List<Long> idsMedicamentoEntregado,
            List<Integer> cantidadesEntregadas,
            List<Boolean> adquiridos,
            List<Boolean> sustituidos,
            List<String> motivosSustitucion
    ) {

        if (
                idsDetalleReceta == null
                        ||
                        idsDetalleReceta.isEmpty()
        ) {

            throw new IllegalStateException(
                    "Debe existir al menos un medicamento "
                            + "en el despacho."
            );
        }


        int cantidad =
                idsDetalleReceta.size();


        if (
                idsMedicamentoEntregado == null
                        ||
                        cantidadesEntregadas == null
                        ||
                        adquiridos == null
                        ||
                        sustituidos == null
                        ||
                        motivosSustitucion == null
        ) {

            throw new IllegalStateException(
                    "Los datos del despacho están incompletos."
            );
        }


        if (
                idsMedicamentoEntregado.size()
                        != cantidad
                        ||
                        cantidadesEntregadas.size()
                                != cantidad
                        ||
                        adquiridos.size()
                                != cantidad
                        ||
                        sustituidos.size()
                                != cantidad
                        ||
                        motivosSustitucion.size()
                                != cantidad
        ) {

            throw new IllegalStateException(
                    "Los datos enviados para el despacho "
                            + "no tienen la misma cantidad "
                            + "de elementos."
            );
        }
    }


    // =====================================================
    // VALIDAR INTEGRIDAD DE DETALLES ENVIADOS
    // =====================================================
    //
    // Esta validación protege contra manipulación del HTML.
    //
    // Los IDs recibidos deben ser exactamente los mismos
    // que existen en la receta almacenada en PostgreSQL.
    //
    // =====================================================

    private void validarDetallesRecetaEnviados(
            List<Long> idsDetalleReceta,
            List<DetalleRecetaMedica> detallesReceta
    ) {

        if (
                idsDetalleReceta == null
                        ||
                        idsDetalleReceta.isEmpty()
        ) {

            throw new IllegalStateException(
                    "No se recibieron los detalles de la receta."
            );
        }


        if (
                detallesReceta == null
                        ||
                        detallesReceta.isEmpty()
        ) {

            throw new IllegalStateException(
                    "La receta no contiene detalles válidos."
            );
        }


        // =================================================
        // VALIDAR MISMA CANTIDAD
        // =================================================

        if (
                idsDetalleReceta.size()
                        !=
                        detallesReceta.size()
        ) {

            throw new IllegalStateException(
                    "La cantidad de detalles enviados "
                            + "no coincide con la receta original."
            );
        }


        // =================================================
        // VALIDAR QUE NO EXISTAN IDS NULOS
        // =================================================

        for (Long idDetalle : idsDetalleReceta) {

            if (idDetalle == null) {

                throw new IllegalStateException(
                        "Existe un detalle de receta "
                                + "sin identificador."
                );
            }
        }


        // =================================================
        // CONVERTIR IDS ENVIADOS A SET
        // =================================================

        Set<Long> idsEnviados =
                new HashSet<>(
                        idsDetalleReceta
                );


        // =================================================
        // DETECTAR IDS DUPLICADOS
        // =================================================
        //
        // Si había:
        //
        // 10, 10
        //
        // la lista tiene tamaño 2,
        // pero el Set tendrá tamaño 1.
        //
        // =================================================

        if (
                idsEnviados.size()
                        !=
                        idsDetalleReceta.size()
        ) {

            throw new IllegalStateException(
                    "Se detectaron detalles de receta duplicados."
            );
        }


        // =================================================
        // OBTENER IDS REALES DE LA RECETA
        // =================================================

        Set<Long> idsReales =
                new HashSet<>();


        for (
                DetalleRecetaMedica detalle :
                detallesReceta
        ) {

            if (
                    detalle == null
                            ||
                            detalle.getIdDetalleRecetaMedica() == null
            ) {

                throw new IllegalStateException(
                        "La receta contiene un detalle "
                                + "sin identificador válido."
                );
            }


            idsReales.add(
                    detalle.getIdDetalleRecetaMedica()
            );
        }


        // =================================================
        // COMPARAR EXACTAMENTE LOS DOS CONJUNTOS
        // =================================================
        //
        // Ejemplo correcto:
        //
        // BD:       [10, 11]
        // recibido: [11, 10]
        //
        // Es válido porque son los mismos detalles.
        //
        // Ejemplo incorrecto:
        //
        // BD:       [10, 11]
        // recibido: [10, 12]
        //
        // Se rechaza.
        //
        // =================================================

        if (
                !idsReales.equals(
                        idsEnviados
                )
        ) {

            throw new IllegalStateException(
                    "Los medicamentos enviados "
                            + "no coinciden con los detalles "
                            + "de la receta original."
            );
        }
    }


    // =====================================================
    // BUSCAR DETALLE DENTRO DE RECETA
    // =====================================================

    private DetalleRecetaMedica buscarDetalleReceta(
            List<DetalleRecetaMedica> detalles,
            Long idDetalleReceta
    ) {

        if (idDetalleReceta == null) {

            throw new IllegalStateException(
                    "Existe un detalle de receta sin identificador."
            );
        }


        return detalles
                .stream()
                .filter(
                        detalle ->
                                detalle
                                        .getIdDetalleRecetaMedica()
                                        .equals(
                                                idDetalleReceta
                                        )
                )
                .findFirst()
                .orElseThrow(
                        () -> new IllegalStateException(
                                "Uno de los medicamentos enviados "
                                        + "no pertenece a la receta."
                        )
                );
    }


    // =====================================================
    // OBTENER MEDICAMENTO ORIGINAL
    // =====================================================

    private Medicamento obtenerMedicamentoOriginal(
            DetalleRecetaMedica detalleReceta
    ) {

        if (
                detalleReceta
                        .getMedicamentoCatalogo()
                        == null
                        ||
                        detalleReceta
                                .getMedicamentoCatalogo()
                                .getIdMedicamento()
                                == null
        ) {

            throw new IllegalStateException(
                    "El medicamento "
                            + detalleReceta.getMedicamento()
                            + " no está vinculado al catálogo "
                            + "y no puede ser despachado automáticamente."
            );
        }


        Long idMedicamento =
                detalleReceta
                        .getMedicamentoCatalogo()
                        .getIdMedicamento();


        return medicamentoRepository
                .findByIdMedicamentoAndEstadoTrue(
                        idMedicamento
                )
                .orElseThrow(
                        () -> new IllegalStateException(
                                "El medicamento prescrito "
                                        + "ya no existe "
                                        + "o está inactivo."
                        )
                );
    }


    // =====================================================
    // REGISTRAR AUDITORÍA
    // =====================================================

    // =====================================================
// NOTIFICACIÓN DE SUSTITUCIÓN DESPUÉS DEL COMMIT
// =====================================================
//
// El correo es una operación secundaria.
//
// El despacho, receta e inventario son operaciones
// críticas y deben confirmarse primero.
//
// Si el correo falla:
//
// - NO se revierte el despacho;
// - NO se devuelve el inventario;
// - NO se cambia nuevamente la receta.
//
// =====================================================

    private void programarNotificacionSustitucionDespuesDeCommit(
            RecetaMedica receta,
            Medicamento medicamentoOriginal,
            Medicamento medicamentoSustituto,
            String motivo
    ) {

        // =================================================
        // VALIDAR MÉDICO
        // =================================================

        if (
                receta == null
                        ||
                        receta.getMedico() == null
        ) {

            System.err.println(
                    "No se pudo programar la notificación "
                            + "de sustitución porque la receta "
                            + "no posee médico."
            );

            return;
        }


        // =================================================
        // EXTRAER DATOS ANTES DE TERMINAR LA TRANSACCIÓN
        // =================================================

        String correoMedico =
                receta.getMedico()
                        .getCorreoElectronico();


        String nombreMedico =
                receta.getMedico()
                        .getNombreCompleto();


        String numeroReceta =
                receta.getNumeroReceta();


        String nombreOriginal =
                medicamentoOriginal != null
                        ? medicamentoOriginal.getNombreMedicamento()
                        : null;


        String nombreSustituto =
                medicamentoSustituto != null
                        ? medicamentoSustituto.getNombreMedicamento()
                        : null;


        String motivoLimpio =
                motivo != null
                        ? motivo.trim()
                        : null;


        // =================================================
        // SI NO HAY CORREO, NO ROMPER EL DESPACHO
        // =================================================

        if (
                correoMedico == null
                        ||
                        correoMedico.isBlank()
        ) {

            System.err.println(
                    "No se pudo notificar la sustitución "
                            + "de la receta "
                            + numeroReceta
                            + " porque el médico no posee correo."
            );

            return;
        }


        // =================================================
        // PROGRAMAR DESPUÉS DEL COMMIT
        // =================================================

        if (
                TransactionSynchronizationManager
                        .isSynchronizationActive()
        ) {

            TransactionSynchronizationManager
                    .registerSynchronization(
                            new TransactionSynchronization() {

                                @Override
                                public void afterCommit() {

                                    try {

                                        correoService
                                                .enviarNotificacionSustitucionMedicamento(
                                                        correoMedico,
                                                        nombreMedico,
                                                        numeroReceta,
                                                        nombreOriginal,
                                                        nombreSustituto,
                                                        motivoLimpio
                                                );


                                    } catch (Exception ex) {

                                        /*
                                         * El correo NO puede revertir
                                         * un despacho ya confirmado.
                                         */

                                        System.err.println(
                                                "El despacho fue confirmado, "
                                                        + "pero no fue posible enviar "
                                                        + "la notificación de sustitución "
                                                        + "al médico. Receta: "
                                                        + numeroReceta
                                                        + ". Error: "
                                                        + ex.getMessage()
                                        );
                                    }
                                }
                            }
                    );

        } else {

            /*
             * Protección adicional.
             *
             * Este método normalmente se ejecutará
             * dentro de confirmarDespacho(), que sí
             * posee @Transactional.
             */

            System.err.println(
                    "No existe una transacción activa para "
                            + "programar la notificación de sustitución "
                            + "de la receta "
                            + numeroReceta
                            + "."
            );
        }
    }

    private void registrarAuditoriaDespacho(
            Usuario farmaceutico,
            Despacho despacho,
            List<DetalleDespacho> detalles
    ) {

        Sucursal sucursal =
                farmaceutico.getSucursal();


        int cantidadDetalles =
                detalles == null
                        ? 0
                        : detalles.size();


        auditoriaService.registrar(

                farmaceutico.getIdUsuario(),

                farmaceutico.getNombreUsuario(),

                farmaceutico
                        .getRol()
                        .getNombreRol(),

                sucursal.getIdSucursal(),

                sucursal.getNombreSucursal(),

                "FARMACIA",

                "CONFIRMAR_DESPACHO",

                "Despacho",

                despacho.getIdDespacho(),

                "Despacho confirmado para la receta "
                        + despacho
                        .getRecetaMedica()
                        .getNumeroReceta()
                        + ". Detalles registrados: "
                        + cantidadDetalles
                        + ". Total: "
                        + despacho.getTotal()
        );
    }
}