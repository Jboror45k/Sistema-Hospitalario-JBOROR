package com.hospital.sistemahospitalario.service;

import com.hospital.sistemahospitalario.dto.CobroLaboratorioDTO;
import com.hospital.sistemahospitalario.model.DetalleOrdenLaboratorio;
import com.hospital.sistemahospitalario.model.OrdenLaboratorio;
import com.hospital.sistemahospitalario.model.OrdenLaboratorio.EstadoOrdenLaboratorio;
import com.hospital.sistemahospitalario.model.Pago;
import com.hospital.sistemahospitalario.model.Pago.EstadoPago;
import com.hospital.sistemahospitalario.model.Pago.MetodoPago;
import com.hospital.sistemahospitalario.repository.DetalleOrdenLaboratorioRepository;
import com.hospital.sistemahospitalario.repository.OrdenLaboratorioRepository;
import com.hospital.sistemahospitalario.repository.PagoRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

/**
 * =========================================================
 * IMPLEMENTACIÓN: Cobro de Laboratorio
 * =========================================================
 *
 * CU-10 - Cobro de Laboratorio en Caja.
 *
 * Responsabilidades:
 *
 * - Buscar órdenes PENDIENTES por número.
 * - Buscar órdenes PENDIENTES por DPI.
 * - Restringir todas las operaciones por sucursal.
 * - Excluir órdenes de laboratorio externas.
 * - Obtener los exámenes de una orden.
 * - Calcular el total utilizando precios históricos.
 * - Evitar cobros duplicados.
 * - Aplicar idempotencia.
 * - Procesar efectivo o tarjeta.
 * - Registrar intentos rechazados.
 * - Registrar pagos aprobados.
 * - Cambiar la orden PENDIENTE -> EN_PROCESO.
 * - Recuperar comprobantes.
 *
 * IMPORTANTE:
 *
 * El monto nunca se recibe desde el navegador.
 *
 * =========================================================
 */
@Service
public class CobroLaboratorioServiceImpl
        implements CobroLaboratorioService {

    // =====================================================
    // REPOSITORIES
    // =====================================================

    private final OrdenLaboratorioRepository
            ordenLaboratorioRepository;

    private final DetalleOrdenLaboratorioRepository
            detalleOrdenLaboratorioRepository;

    private final PagoRepository
            pagoRepository;

    // =====================================================
    // CONSTRUCTOR
    // =====================================================

    public CobroLaboratorioServiceImpl(
            OrdenLaboratorioRepository ordenLaboratorioRepository,
            DetalleOrdenLaboratorioRepository detalleOrdenLaboratorioRepository,
            PagoRepository pagoRepository
    ) {

        this.ordenLaboratorioRepository =
                ordenLaboratorioRepository;

        this.detalleOrdenLaboratorioRepository =
                detalleOrdenLaboratorioRepository;

        this.pagoRepository =
                pagoRepository;
    }

    // =====================================================
    // BUSCAR ORDEN PENDIENTE POR NÚMERO
    // =====================================================

    @Override
    @Transactional(readOnly = true)
    public Optional<OrdenLaboratorio>
    buscarOrdenPendientePorNumero(
            String numeroOrden,
            Long idSucursal
    ) {

        String numeroValidado =
                validarNumeroOrden(
                        numeroOrden
                );

        validarSucursal(
                idSucursal
        );

        return ordenLaboratorioRepository
                .findByNumeroOrdenAndCitaSucursalIdSucursalAndEstadoAndOrdenExternaFalse(
                        numeroValidado,
                        idSucursal,
                        EstadoOrdenLaboratorio.PENDIENTE
                );
    }

    // =====================================================
    // BUSCAR ÓRDENES PENDIENTES POR DPI
    // =====================================================

    @Override
    @Transactional(readOnly = true)
    public List<OrdenLaboratorio>
    buscarOrdenesPendientesPorDpi(
            String dpi,
            Long idSucursal
    ) {

        String dpiValidado =
                validarDpi(
                        dpi
                );

        validarSucursal(
                idSucursal
        );

        return ordenLaboratorioRepository
                .findByCitaPacienteDpiAndCitaSucursalIdSucursalAndEstadoAndOrdenExternaFalseOrderByFechaHoraCreacionDesc(
                        dpiValidado,
                        idSucursal,
                        EstadoOrdenLaboratorio.PENDIENTE
                );
    }

    // =====================================================
    // BUSCAR ORDEN PENDIENTE POR ID
    // =====================================================

    @Override
    @Transactional(readOnly = true)
    public Optional<OrdenLaboratorio>
    buscarOrdenPendientePorId(
            Long idOrdenLaboratorio,
            Long idSucursal
    ) {

        validarIdOrden(
                idOrdenLaboratorio
        );

        validarSucursal(
                idSucursal
        );

        return ordenLaboratorioRepository
                .findByIdOrdenLaboratorioAndCitaSucursalIdSucursalAndEstadoAndOrdenExternaFalse(
                        idOrdenLaboratorio,
                        idSucursal,
                        EstadoOrdenLaboratorio.PENDIENTE
                );
    }

    // =====================================================
    // LISTAR DETALLES
    // =====================================================

    @Override
    @Transactional(readOnly = true)
    public List<DetalleOrdenLaboratorio>
    listarDetallesOrden(
            Long idOrdenLaboratorio,
            Long idSucursal
    ) {

        OrdenLaboratorio orden =
                buscarOrdenInternaSegura(
                        idOrdenLaboratorio,
                        idSucursal
                );

        return cargarDetalles(
                orden.getIdOrdenLaboratorio()
        );
    }

    // =====================================================
    // CALCULAR TOTAL
    // =====================================================

    @Override
    @Transactional(readOnly = true)
    public BigDecimal calcularMontoTotal(
            Long idOrdenLaboratorio,
            Long idSucursal
    ) {

        OrdenLaboratorio orden =
                buscarOrdenInternaSegura(
                        idOrdenLaboratorio,
                        idSucursal
                );

        List<DetalleOrdenLaboratorio> detalles =
                cargarDetalles(
                        orden.getIdOrdenLaboratorio()
                );

        return calcularTotalDesdeDetalles(
                detalles
        );
    }

    // =====================================================
    // REGISTRAR COBRO
    // =====================================================

    @Override
    @Transactional
    public Pago registrarCobro(
            CobroLaboratorioDTO cobroLaboratorioDTO,
            Long idSucursal
    ) {

        // =================================================
        // 1. VALIDAR DATOS BÁSICOS
        // =================================================

        validarDto(
                cobroLaboratorioDTO
        );

        validarSucursal(
                idSucursal
        );

        Long idOrdenLaboratorio =
                cobroLaboratorioDTO
                        .getIdOrdenLaboratorio();

        String uuidIdempotencia =
                validarUuid(
                        cobroLaboratorioDTO
                                .getUuidIdempotencia()
                );

        // =================================================
        // 2. IDEMPOTENCIA
        //
        // Se verifica antes del estado PENDIENTE.
        //
        // Esto permite que un reenvío del mismo formulario
        // pueda recuperar el resultado original incluso
        // después de que la orden ya pasó a EN_PROCESO.
        // =================================================

        Optional<Pago> pagoExistente =
                pagoRepository
                        .findByUuidIdempotencia(
                                uuidIdempotencia
                        );

        if (pagoExistente.isPresent()) {

            return validarPagoIdempotente(
                    pagoExistente.get(),
                    idOrdenLaboratorio,
                    idSucursal
            );
        }

        // =================================================
        // 3. BLOQUEAR ORDEN
        //
        // Evita que dos cajeros cobren simultáneamente
        // la misma orden.
        // =================================================

        Optional<OrdenLaboratorio> ordenBloqueada =
                ordenLaboratorioRepository
                        .buscarOrdenParaCobroConBloqueo(
                                idOrdenLaboratorio,
                                idSucursal,
                                EstadoOrdenLaboratorio.PENDIENTE
                        );

        // =================================================
        // 4. LA ORDEN YA NO ESTÁ PENDIENTE
        //
        // Si fue un doble clic simultáneo, revisamos otra
        // vez el UUID después de esperar el bloqueo.
        // =================================================

        if (ordenBloqueada.isEmpty()) {

            Optional<Pago> pagoPosterior =
                    pagoRepository
                            .findByUuidIdempotencia(
                                    uuidIdempotencia
                            );

            if (pagoPosterior.isPresent()) {

                return validarPagoIdempotente(
                        pagoPosterior.get(),
                        idOrdenLaboratorio,
                        idSucursal
                );
            }

            throw new IllegalStateException(
                    "La orden de laboratorio no se encuentra "
                            + "pendiente de pago o no pertenece "
                            + "a su sucursal."
            );
        }

        OrdenLaboratorio orden =
                ordenBloqueada.get();

// =================================================
// 5. VOLVER A COMPROBAR IDEMPOTENCIA
//
// Mientras esperábamos el bloqueo, otra petición
// con el mismo UUID pudo haber terminado.
//
// Esto es especialmente importante cuando el
// intento anterior fue RECHAZADO, porque en ese
// caso la orden continúa PENDIENTE.
// =================================================

        Optional<Pago> pagoExistenteDespuesDelBloqueo =
                pagoRepository
                        .findByUuidIdempotencia(
                                uuidIdempotencia
                        );

        if (pagoExistenteDespuesDelBloqueo.isPresent()) {

            return validarPagoIdempotente(
                    pagoExistenteDespuesDelBloqueo.get(),
                    idOrdenLaboratorio,
                    idSucursal
            );
        }

// =================================================
// 6. COMPROBAR DOBLE COBRO
// =================================================


        boolean pagoAprobadoExistente =
                pagoRepository
                        .existsByOrdenLaboratorioIdOrdenLaboratorioAndCitaSucursalIdSucursalAndEstado(
                                idOrdenLaboratorio,
                                idSucursal,
                                EstadoPago.APROBADO
                        );

        if (pagoAprobadoExistente) {

            throw new IllegalStateException(
                    "La orden de laboratorio ya posee "
                            + "un pago aprobado."
            );
        }

        // =================================================
        // 6. VALIDAR ORDEN
        // =================================================

        if (orden.isOrdenExterna()) {

            throw new IllegalStateException(
                    "Las órdenes de laboratorio externas "
                            + "no pueden cobrarse mediante este módulo."
            );
        }

        if (!orden.estaPendiente()) {

            throw new IllegalStateException(
                    "La orden de laboratorio no se encuentra "
                            + "pendiente de pago."
            );
        }

        // =================================================
        // 7. OBTENER EXÁMENES
        // =================================================

        List<DetalleOrdenLaboratorio> detalles =
                cargarDetalles(
                        orden.getIdOrdenLaboratorio()
                );

        // =================================================
        // 8. CALCULAR MONTO EN SERVIDOR
        // =================================================

        BigDecimal montoTotal =
                calcularTotalDesdeDetalles(
                        detalles
                );

        // =================================================
        // 9. VALIDAR MÉTODO DE PAGO
        // =================================================

        MetodoPago metodoPago =
                cobroLaboratorioDTO
                        .getMetodoPago();

        validarMetodoPago(
                metodoPago
        );

        // =================================================
        // 10. DATOS DEL MÉTODO
        // =================================================

        String ultimos4 =
                null;

        BigDecimal montoRecibido =
                null;

        if (MetodoPago.EFECTIVO.equals(
                metodoPago
        )) {

            montoRecibido =
                    validarMontoRecibido(
                            cobroLaboratorioDTO
                                    .getMontoRecibido(),
                            montoTotal
                    );

        } else {

            ultimos4 =
                    validarUltimos4(
                            cobroLaboratorioDTO
                                    .getUltimos4Tarjeta()
                    );
        }

        // =================================================
        // 11. CREAR INTENTO DE PAGO
        // =================================================

        Pago pago =
                new Pago(
                        orden,
                        montoTotal,
                        metodoPago,
                        ultimos4,
                        montoRecibido,
                        uuidIdempotencia
                );

        // =================================================
        // 12. SIMULAR TARJETA RECHAZADA
        //
        // Igual que CU-06:
        // últimos 4 = 0000.
        //
        // La orden permanece PENDIENTE.
        // =================================================

        if (!MetodoPago.EFECTIVO.equals(
                metodoPago
        )
                &&
                "0000".equals(
                        ultimos4
                )) {

            pago.marcarRechazado();

            return pagoRepository
                    .save(
                            pago
                    );
        }

        // =================================================
        // 13. APROBAR PAGO
        // =================================================

        String numeroTransaccion =
                generarNumeroTransaccion();

        pago.marcarAprobado(
                numeroTransaccion
        );

        // =================================================
        // 14. CAMBIAR ESTADO DE LA ORDEN
        //
        // PENDIENTE -> EN_PROCESO
        //
        // Solamente ocurre después de que el pago
        // ha sido aprobado.
        // =================================================

        orden.iniciarProcesamiento();

        ordenLaboratorioRepository
                .save(
                        orden
                );

        // =================================================
        // 15. GUARDAR PAGO
        // =================================================

        return pagoRepository
                .save(
                        pago
                );
    }

    // =====================================================
    // BUSCAR PAGO APROBADO POR ORDEN
    // =====================================================

    @Override
    @Transactional(readOnly = true)
    public Optional<Pago> buscarPagoAprobadoPorOrden(
            Long idOrdenLaboratorio,
            Long idSucursal
    ) {

        validarIdOrden(
                idOrdenLaboratorio
        );

        validarSucursal(
                idSucursal
        );

        return pagoRepository
                .findFirstByOrdenLaboratorioIdOrdenLaboratorioAndCitaSucursalIdSucursalAndEstadoOrderByFechaCreacionDesc(
                        idOrdenLaboratorio,
                        idSucursal,
                        EstadoPago.APROBADO
                );
    }

    // =====================================================
    // BUSCAR COMPROBANTE POR TRANSACCIÓN
    // =====================================================

    @Override
    @Transactional(readOnly = true)
    public Optional<Pago> buscarPorNumeroTransaccion(
            String numeroTransaccion,
            Long idSucursal
    ) {

        if (numeroTransaccion == null
                || numeroTransaccion.isBlank()) {

            return Optional.empty();
        }

        validarSucursal(
                idSucursal
        );

        return pagoRepository
                .findByNumeroTransaccionAndCitaSucursalIdSucursalAndOrdenLaboratorioIsNotNull(
                        numeroTransaccion.trim(),
                        idSucursal
                );
    }

    // =====================================================
    // COMPROBAR SI LA ORDEN YA ESTÁ PAGADA
    // =====================================================

    @Override
    @Transactional(readOnly = true)
    public boolean ordenYaPagada(
            Long idOrdenLaboratorio,
            Long idSucursal
    ) {

        if (idOrdenLaboratorio == null
                || idOrdenLaboratorio <= 0) {

            return false;
        }

        validarSucursal(
                idSucursal
        );

        return pagoRepository
                .existsByOrdenLaboratorioIdOrdenLaboratorioAndCitaSucursalIdSucursalAndEstado(
                        idOrdenLaboratorio,
                        idSucursal,
                        EstadoPago.APROBADO
                );
    }

    // =====================================================
    // BUSCAR ORDEN INTERNA SEGURA
    //
    // Esta búsqueda NO exige estado PENDIENTE.
    //
    // Es necesaria también para consultar detalles de
    // una orden después de que pasó a EN_PROCESO.
    // =====================================================

    private OrdenLaboratorio buscarOrdenInternaSegura(
            Long idOrdenLaboratorio,
            Long idSucursal
    ) {

        validarIdOrden(
                idOrdenLaboratorio
        );

        validarSucursal(
                idSucursal
        );

        OrdenLaboratorio orden =
                ordenLaboratorioRepository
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

        if (orden.isOrdenExterna()) {

            throw new IllegalStateException(
                    "La orden corresponde a un laboratorio externo "
                            + "y no puede procesarse mediante Caja."
            );
        }

        return orden;
    }

    // =====================================================
    // CARGAR DETALLES
    // =====================================================

    private List<DetalleOrdenLaboratorio> cargarDetalles(
            Long idOrdenLaboratorio
    ) {

        List<DetalleOrdenLaboratorio> detalles =
                detalleOrdenLaboratorioRepository
                        .findByOrdenLaboratorioIdOrdenLaboratorioOrderByNombreExamenAsc(
                                idOrdenLaboratorio
                        );

        if (detalles == null
                || detalles.isEmpty()) {

            throw new IllegalStateException(
                    "La orden de laboratorio no contiene "
                            + "exámenes para cobrar."
            );
        }

        return detalles;
    }

    // =====================================================
    // CALCULAR TOTAL DESDE PRECIOS HISTÓRICOS
    // =====================================================

    private BigDecimal calcularTotalDesdeDetalles(
            List<DetalleOrdenLaboratorio> detalles
    ) {

        if (detalles == null
                || detalles.isEmpty()) {

            throw new IllegalStateException(
                    "La orden de laboratorio no contiene "
                            + "exámenes para cobrar."
            );
        }

        BigDecimal total =
                BigDecimal.ZERO;

        for (
                DetalleOrdenLaboratorio detalle
                : detalles
        ) {

            BigDecimal precio =
                    detalle.getPrecioExamen();

            if (precio == null) {

                throw new IllegalStateException(
                        "Uno de los exámenes de la orden "
                                + "no tiene un precio válido."
                );
            }

            if (precio.compareTo(
                    BigDecimal.ZERO
            ) < 0) {

                throw new IllegalStateException(
                        "Uno de los exámenes de la orden "
                                + "contiene un precio inválido."
                );
            }

            total =
                    total.add(
                            precio
                    );
        }

        total =
                total.setScale(
                        2,
                        RoundingMode.HALF_UP
                );

        /*
         * Pago requiere un monto mayor a cero.
         */
        if (total.compareTo(
                BigDecimal.ZERO
        ) <= 0) {

            throw new IllegalStateException(
                    "La orden de laboratorio no posee "
                            + "un monto total válido para cobro."
            );
        }

        return total;
    }

    // =====================================================
    // VALIDAR PAGO IDEMPOTENTE
    // =====================================================

    private Pago validarPagoIdempotente(
            Pago pago,
            Long idOrdenLaboratorio,
            Long idSucursal
    ) {

        if (pago == null) {

            throw new IllegalStateException(
                    "No fue posible recuperar el intento de pago."
            );
        }

        if (pago.getOrdenLaboratorio() == null
                || pago.getOrdenLaboratorio()
                .getIdOrdenLaboratorio() == null
                || !idOrdenLaboratorio.equals(
                pago.getOrdenLaboratorio()
                        .getIdOrdenLaboratorio()
        )) {

            throw new IllegalStateException(
                    "El identificador del cobro "
                            + "ya fue utilizado."
            );
        }

        if (pago.getCita() == null
                || pago.getCita()
                .getSucursal() == null
                || pago.getCita()
                .getSucursal()
                .getIdSucursal() == null
                || !idSucursal.equals(
                pago.getCita()
                        .getSucursal()
                        .getIdSucursal()
        )) {

            throw new IllegalStateException(
                    "El cobro indicado no pertenece "
                            + "a su sucursal."
            );
        }

        return pago;
    }

    // =====================================================
    // VALIDAR DTO
    // =====================================================

    private void validarDto(
            CobroLaboratorioDTO cobroLaboratorioDTO
    ) {

        if (cobroLaboratorioDTO == null) {

            throw new IllegalArgumentException(
                    "Los datos del cobro son obligatorios."
            );
        }

        validarIdOrden(
                cobroLaboratorioDTO
                        .getIdOrdenLaboratorio()
        );

        if (cobroLaboratorioDTO
                .getMetodoPago() == null) {

            throw new IllegalArgumentException(
                    "Debe seleccionar un método de pago."
            );
        }
    }

    // =====================================================
    // VALIDAR ID DE ORDEN
    // =====================================================

    private void validarIdOrden(
            Long idOrdenLaboratorio
    ) {

        if (idOrdenLaboratorio == null
                || idOrdenLaboratorio <= 0) {

            throw new IllegalArgumentException(
                    "Debe seleccionar una orden "
                            + "de laboratorio válida."
            );
        }
    }

    // =====================================================
    // VALIDAR SUCURSAL
    // =====================================================

    private void validarSucursal(
            Long idSucursal
    ) {

        if (idSucursal == null
                || idSucursal <= 0) {

            throw new IllegalArgumentException(
                    "La sucursal del cajero es obligatoria."
            );
        }
    }

    // =====================================================
    // VALIDAR NÚMERO DE ORDEN
    // =====================================================

    private String validarNumeroOrden(
            String numeroOrden
    ) {

        if (numeroOrden == null
                || numeroOrden.isBlank()) {

            throw new IllegalArgumentException(
                    "Debe ingresar el número de la orden "
                            + "de laboratorio."
            );
        }

        return numeroOrden
                .trim()
                .toUpperCase(
                        Locale.ROOT
                );
    }

    // =====================================================
    // VALIDAR DPI
    // RN-GLOBAL-001
    // =====================================================

    private String validarDpi(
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

        return valor;
    }

    // =====================================================
    // VALIDAR MÉTODO DE PAGO
    // =====================================================

    private void validarMetodoPago(
            MetodoPago metodoPago
    ) {

        if (metodoPago == null) {

            throw new IllegalArgumentException(
                    "Debe seleccionar un método de pago."
            );
        }

        boolean permitido =
                MetodoPago.EFECTIVO.equals(
                        metodoPago
                )
                        ||
                        MetodoPago.VISA.equals(
                                metodoPago
                        )
                        ||
                        MetodoPago.MASTERCARD.equals(
                                metodoPago
                        )
                        ||
                        MetodoPago.DEBITO.equals(
                                metodoPago
                        );

        if (!permitido) {

            throw new IllegalArgumentException(
                    "El método de pago seleccionado "
                            + "no está disponible."
            );
        }
    }

    // =====================================================
    // VALIDAR MONTO RECIBIDO
    // =====================================================

    private BigDecimal validarMontoRecibido(
            BigDecimal montoRecibido,
            BigDecimal montoTotal
    ) {

        if (montoRecibido == null) {

            throw new IllegalArgumentException(
                    "Debe ingresar el monto recibido."
            );
        }

        if (montoRecibido.compareTo(
                BigDecimal.ZERO
        ) <= 0) {

            throw new IllegalArgumentException(
                    "El monto recibido debe ser mayor a cero."
            );
        }

        BigDecimal recibidoNormalizado =
                montoRecibido.setScale(
                        2,
                        RoundingMode.HALF_UP
                );

        if (recibidoNormalizado.compareTo(
                montoTotal
        ) < 0) {

            throw new IllegalArgumentException(
                    "El monto recibido (Q"
                            + recibidoNormalizado
                            + ") es menor al monto a cobrar (Q"
                            + montoTotal
                            + ")."
            );
        }

        return recibidoNormalizado;
    }

    // =====================================================
    // VALIDAR ÚLTIMOS 4
    // =====================================================

    private String validarUltimos4(
            String ultimos4
    ) {

        if (ultimos4 == null
                || ultimos4.isBlank()) {

            throw new IllegalArgumentException(
                    "Ingrese los últimos 4 dígitos "
                            + "de la tarjeta."
            );
        }

        String valor =
                ultimos4.trim();

        if (!valor.matches(
                "\\d{4}"
        )) {

            throw new IllegalArgumentException(
                    "Los últimos 4 dígitos de la tarjeta "
                            + "deben ser numéricos."
            );
        }

        return valor;
    }

    // =====================================================
    // VALIDAR UUID
    // =====================================================

    private String validarUuid(
            String uuid
    ) {

        if (uuid == null
                || uuid.isBlank()) {

            throw new IllegalArgumentException(
                    "El identificador del cobro "
                            + "es obligatorio."
            );
        }

        try {

            return UUID
                    .fromString(
                            uuid.trim()
                    )
                    .toString();

        } catch (IllegalArgumentException ex) {

            throw new IllegalArgumentException(
                    "El identificador del cobro "
                            + "no es válido."
            );
        }
    }

    // =====================================================
    // GENERAR NÚMERO DE TRANSACCIÓN
    // =====================================================

    private String generarNumeroTransaccion() {

        String numeroTransaccion;

        do {

            numeroTransaccion =
                    "CAJA-LAB-"
                            + UUID.randomUUID()
                            .toString()
                            .replace(
                                    "-",
                                    ""
                            )
                            .toUpperCase(
                                    Locale.ROOT
                            );

        } while (
                pagoRepository
                        .existsByNumeroTransaccion(
                                numeroTransaccion
                        )
        );

        return numeroTransaccion;
    }
}